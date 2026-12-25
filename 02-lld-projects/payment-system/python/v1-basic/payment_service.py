"""PaymentService for payment-system (v1-basic)."""

from typing import Optional

from payment_gateway import PaymentGateway
from payment_request import PaymentRequest
from payment_status import PaymentStatus
from transaction_store import TransactionRecord, TransactionStore


class PaymentService:
    """Core v1 payment service orchestrating intent validation and gateway charge."""

    def __init__(
        self,
        gateway: Optional[PaymentGateway] = None,
        store: Optional[TransactionStore] = None,
    ) -> None:
        self.id = "PaymentService"
        self.gateway = gateway or PaymentGateway()
        self.store = store or TransactionStore()
        self._tx_seq = 0

    def process_payment(self, request: PaymentRequest) -> TransactionRecord:
        self._tx_seq += 1
        tx_id = f"tx_{self._tx_seq}"
        record = TransactionRecord(
            tx_id=tx_id,
            request=request,
            status=PaymentStatus.CREATED,
        )
        self.store.save(record)

        record.status = PaymentStatus.RUNNING
        self.store.save(record)

        success, gw_ref = self.gateway.charge(request)
        if success:
            record.status = PaymentStatus.SUCCEEDED
            record.gateway_ref = gw_ref
        else:
            record.status = PaymentStatus.FAILED
        self.store.save(record)
        return record

    def describe(self) -> str:
        return f"PaymentService:{self.id}"
