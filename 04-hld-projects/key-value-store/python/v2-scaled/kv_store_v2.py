import hashlib
import bisect

class HashRing:
    def __init__(self, replicas=3):
        self.replicas = replicas
        self.ring = []
        self.nodes = set()
        
    def add_node(self, node):
        self.nodes.add(node)
        for i in range(self.replicas):
            key = self._hash(f"{node}:{i}")
            bisect.insort(self.ring, (key, node))
            
    def remove_node(self, node):
        self.nodes.remove(node)
        self.ring = [(k, n) for k, n in self.ring if n != node]
        
    def get_node(self, key):
        if not self.ring:
            return None
        h = self._hash(key)
        idx = bisect.bisect(self.ring, (h, ""))
        if idx == len(self.ring):
            idx = 0
        return self.ring[idx][1]
        
    def _hash(self, key):
        return int(hashlib.md5(key.encode('utf-8')).hexdigest(), 16)
