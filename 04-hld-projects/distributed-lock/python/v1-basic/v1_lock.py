
class LockV1:
    def __init__(self):
        self.locked = False
    def acquire(self):
        if not self.locked:
            self.locked = True
            return True
        return False
    def release(self):
        self.locked = False
