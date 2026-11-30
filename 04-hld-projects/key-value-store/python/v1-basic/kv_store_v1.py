import time

class WAL:
    def __init__(self):
        self.entries = []
    
    def append(self, key, value):
        self.entries.append((key, value))

class LSMStore:
    def __init__(self):
        self.memtable = {}
        self.wal = WAL()
    
    def put(self, key, value):
        self.wal.append(key, value)
        self.memtable[key] = value
        
    def get(self, key):
        return self.memtable.get(key, None)
