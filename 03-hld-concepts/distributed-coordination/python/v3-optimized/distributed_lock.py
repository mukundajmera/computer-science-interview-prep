"""Lease lock server with a fair FIFO wait queue, plus the v2 fencing store.

v2 added `FencedStore`, which refuses writes that carry a stale fencing token.
v3 adds fairness: a client that waits for a held lock joins a queue on the
server, and when the lock frees up only the client at the head may take it, so
a late arrival cannot jump ahead of clients that have waited longer. A waiter
that stops polling for `queue_timeout` is dropped, so a crashed waiter cannot
block the line.
"""
import time
import threading
import uuid


class FencedStore:
    """Key-value store that rejects writes carrying a stale fencing token."""

    def __init__(self):
        self._values = {}
        self._highest = {}  # key -> highest token seen
        self._lock = threading.Lock()

    def write(self, key, token, value):
        """Store `value` unless `token` is older than the newest token seen for `key`."""
        if not isinstance(key, str):
            raise ValueError("key must be a string")
        if isinstance(token, bool) or not isinstance(token, int) or token < 1:
            raise ValueError("token must be a positive int")
        with self._lock:
            if token < self._highest.get(key, 0):
                return False
            self._highest[key] = token
            self._values[key] = value
            return True

    def read(self, key):
        with self._lock:
            return self._values.get(key)

    def highest_token(self, key):
        with self._lock:
            return self._highest.get(key, 0)


class LockServer:
    def __init__(self, clock=time.time, queue_timeout=5.0):
        if isinstance(queue_timeout, bool) or not isinstance(queue_timeout, (int, float)) or queue_timeout <= 0:
            raise ValueError("queue_timeout must be > 0")
        self._clock = clock
        self._queue_timeout = queue_timeout
        self._queues = {}  # lock_name -> [[client_id, last_seen], ...] in arrival order
        self._locks = {}  # lock_name -> { 'owner': client_id, 'token': int, 'expires_at': float }
        self._fencing_token = 0
        self._lock = threading.Lock()

    def _live_queue(self, lock_name, now):
        """The wait queue for a lock with the waiters that stopped polling removed."""
        queue = [e for e in self._queues.get(lock_name, []) if now - e[1] < self._queue_timeout]
        if queue:
            self._queues[lock_name] = queue
        else:
            self._queues.pop(lock_name, None)
        return queue

    def acquire(self, lock_name, client_id, ttl, wait=False):
        """Take the lock. With `wait=True` a refused client joins the queue and keeps its place."""
        with self._lock:
            now = self._clock()
            queue = self._live_queue(lock_name, now)
            info = self._locks.get(lock_name)
            live = info is not None and info['expires_at'] > now
            mine = live and info['owner'] == client_id
            at_head = bool(queue) and queue[0][0] == client_id
            if not mine and (live or (queue and not at_head)):
                if wait:
                    for entry in queue:
                        if entry[0] == client_id:
                            entry[1] = now
                            break
                    else:
                        self._queues.setdefault(lock_name, []).append([client_id, now])
                return None
            if at_head:
                queue.pop(0)
                self._live_queue(lock_name, now)

            self._fencing_token += 1
            token = self._fencing_token
            self._locks[lock_name] = {
                'owner': client_id,
                'token': token,
                'expires_at': now + ttl
            }
            return token

    def cancel(self, lock_name, client_id):
        """Leave the wait queue. Returns True when the client was waiting."""
        with self._lock:
            before = self._live_queue(lock_name, self._clock())
            queue = [e for e in before if e[0] != client_id]
            if queue:
                self._queues[lock_name] = queue
            else:
                self._queues.pop(lock_name, None)
            return len(queue) != len(before)

    def queue_length(self, lock_name):
        with self._lock:
            return len(self._live_queue(lock_name, self._clock()))

    def renew(self, lock_name, client_id, ttl, token):
        with self._lock:
            now = self._clock()
            if lock_name not in self._locks:
                return False

            lock_info = self._locks[lock_name]

            # Check owner and token
            if lock_info['owner'] != client_id or lock_info['token'] != token:
                return False

            if lock_info['expires_at'] < now:
                return False # Lease expired, must re-acquire

            self._locks[lock_name]['expires_at'] = now + ttl
            return True

    def release(self, lock_name, client_id, token):
        with self._lock:
            if lock_name not in self._locks:
                return False

            lock_info = self._locks[lock_name]
            if lock_info['owner'] != client_id or lock_info['token'] != token:
                return False

            del self._locks[lock_name]
            return True


class DistributedLock:
    def __init__(self, server, lock_name, ttl=5.0, heartbeat_interval=2.0):
        self.server = server
        self.lock_name = lock_name
        self.client_id = str(uuid.uuid4())
        self.ttl = ttl
        self.heartbeat_interval = heartbeat_interval

        self.token = None
        self._stop_heartbeat = threading.Event()
        self._heartbeat_thread = None
        self._lock = threading.Lock()

    def acquire(self, blocking=True, timeout=None):
        start_time = time.time()
        while True:
            token = self.server.acquire(self.lock_name, self.client_id, self.ttl, wait=blocking)
            if token is not None:
                with self._lock:
                    self.token = token
                    self._stop_heartbeat.clear()
                    self._heartbeat_thread = threading.Thread(target=self._heartbeat, daemon=True)
                    self._heartbeat_thread.start()
                return token

            if not blocking:
                return None

            if timeout is not None and time.time() - start_time >= timeout:
                self.server.cancel(self.lock_name, self.client_id)
                return None

            time.sleep(0.1)

    def _heartbeat(self):
        while not self._stop_heartbeat.is_set():
            # Wait with smaller steps to respond quickly to stop events
            slept = 0
            while slept < self.heartbeat_interval:
                if self._stop_heartbeat.is_set():
                    break
                time.sleep(0.1)
                slept += 0.1

            if self._stop_heartbeat.is_set():
                break

            with self._lock:
                if self.token is None:
                    break
                success = self.server.renew(self.lock_name, self.client_id, self.ttl, self.token)
                if not success:
                    # Lease lost
                    self.token = None
                    break

    def release(self):
        with self._lock:
            if self.token is None:
                return False

            self._stop_heartbeat.set()
            # Wait for heartbeat thread to stop if we are not on it
            if self._heartbeat_thread and self._heartbeat_thread != threading.current_thread():
                self._heartbeat_thread.join(timeout=0.5)

            success = self.server.release(self.lock_name, self.client_id, self.token)
            self.token = None
            return success


if __name__ == "__main__":
    now = [0.0]
    server = LockServer(clock=lambda: now[0], queue_timeout=30)
    print("a:", server.acquire("job", "a", ttl=10))
    print("b waits:", server.acquire("job", "b", ttl=10, wait=True))
    print("c waits:", server.acquire("job", "c", ttl=10, wait=True))
    now[0] = 11.0
    print("c tries first, queue head is b:", server.acquire("job", "c", ttl=10, wait=True))
    print("b gets it:", server.acquire("job", "b", ttl=10, wait=True))
    print("waiting:", server.queue_length("job"))
