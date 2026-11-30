import time

class LockV2:
    def __init__(self):
        self.locked = False
        self.expires = 0
    def acquire(self):
        now = time.time()
        if not self.locked or now > self.expires:
            self.locked = True
            self.expires = now + 1
            return True
        return False
    def release(self):
        self.locked = False
