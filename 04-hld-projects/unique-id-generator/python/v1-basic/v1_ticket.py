class TicketServer:
    def __init__(self):
        self.val = 0
    def next_id(self):
        self.val += 1
        return self.val
