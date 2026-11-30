
class FencingLock:
    def __init__(self):
        self.token = 0
        self.locked = False
    def acquire(self):
        if not self.locked:
            self.locked = True
            self.token += 1
            return self.token
        return 0
    def release(self):
        self.locked = False

class Resource:
    def __init__(self):
        self.last_token = 0
    def write(self, token, val):
        if token < self.last_token:
            return False # reject stale holder
        self.last_token = token
        return True
