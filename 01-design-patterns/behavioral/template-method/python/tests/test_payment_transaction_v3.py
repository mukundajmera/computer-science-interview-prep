import importlib.util
from pathlib import Path

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


payment_v3 = load_module(
    "payment_transaction_template_v3", "python/v3-advanced/payment_transaction_template.py"
)


def test_successful_payment_is_audited():
    card = payment_v3.CreditCardProcessor()
    result = card.process_payment("TXN-101", 250.0, "USD")
    assert result.success is True
    assert result.message == "Success"
    assert result.audit_logs[-1] == "Transaction committed successfully"
    assert "Audit record stored for TXN-101" in result.audit_logs
    assert not any("Compensation" in line for line in result.audit_logs)


def test_fraud_check_blocks_large_amounts_at_the_boundary():
    card = payment_v3.CreditCardProcessor()
    blocked = card.process_payment("TXN-102", 10000.0, "USD")
    assert blocked.success is False
    assert blocked.message == "Fraud check failed"
    assert any("Compensation executed" in line for line in blocked.audit_logs)
    assert not any("charged" in line for line in blocked.audit_logs)
    assert card.process_payment("TXN-102b", 9999.99, "USD").success is True


def test_debit_failure_triggers_compensation():
    crypto = payment_v3.HighRiskCryptoProcessor(simulate_network_drop=True)
    result = crypto.process_payment("TXN-103", 500.0, "ETH")
    assert result.success is False
    assert result.message == "Payment debit declined"
    assert any("Compensation executed for TXN-103: Debit failure" in l for l in result.audit_logs)


def test_crypto_processor_skips_fraud_check_hook():
    crypto = payment_v3.HighRiskCryptoProcessor()
    result = crypto.process_payment("TXN-104", 50000.0, "BTC")
    assert result.success is True


def test_invalid_amount_and_preauth_decline_short_circuit():
    card = payment_v3.CreditCardProcessor()
    for amount in (0, -5.0):
        result = card.process_payment("TXN-105", amount, "USD")
        assert result.success is False
        assert result.message == "Invalid amount"
        assert not any("pre-auth" in line for line in result.audit_logs)

    class Declining(payment_v3.CreditCardProcessor):
        def pre_authorize(self, txn_id: str, amount: float) -> bool:
            return False

    declined = Declining().process_payment("TXN-106", 10.0, "USD")
    assert declined.message == "Pre-auth failed"
    assert not any("Compensation" in line for line in declined.audit_logs)
