"""Tests for the Proxy v2 protection proxy (v2-variant track)."""
import importlib.util
import os
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))


def _load(track, name, alias):
    path = os.path.join(HERE, "..", track, name + ".py")
    spec = importlib.util.spec_from_file_location(alias, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


# The unit has two v2 folders with a same-named module. v2-variant keeps the
# Document ABC on the proxy; v2-pythonic adds __getattr__ delegation.
VARIANT = _load("v2-variant", "protection_proxy", "protection_proxy_variant_v2")
PYTHONIC = _load("v2-pythonic", "protection_proxy", "protection_proxy_pythonic_v2")


class TestProtectionProxyV2Variant(unittest.TestCase):
    def setUp(self):
        self.document = VARIANT.RealDocument("a.txt")

    def proxy(self, *roles):
        return VARIANT.ProtectedDocumentProxy(self.document, VARIANT.User("u", set(roles)))

    def test_reader_reads_but_cannot_write_or_delete(self):
        proxy = self.proxy("reader")
        self.assertEqual(proxy.read(), "Document content for: a.txt")
        with self.assertRaises(PermissionError):
            proxy.write("x")
        with self.assertRaises(PermissionError):
            proxy.delete()
        self.assertFalse(self.document.deleted)
        self.assertEqual(self.document.read(), "Document content for: a.txt")

    def test_writer_writes_but_cannot_read_or_delete(self):
        proxy = self.proxy("writer")
        proxy.write("new")
        self.assertEqual(self.document.read(), "new")
        with self.assertRaises(PermissionError):
            proxy.read()
        with self.assertRaises(PermissionError):
            proxy.delete()

    def test_admin_can_do_everything(self):
        proxy = self.proxy("admin")
        proxy.write("admin text")
        self.assertEqual(proxy.read(), "admin text")
        self.assertEqual(proxy.delete(), "Document deleted: a.txt")
        self.assertTrue(self.document.deleted)

    def test_user_without_roles_is_denied_everything(self):
        proxy = self.proxy()
        for call in (proxy.read, proxy.delete):
            with self.assertRaises(PermissionError):
                call()
        with self.assertRaises(PermissionError):
            proxy.write("x")

    def test_denied_messages_name_the_missing_permission(self):
        proxy = self.proxy()
        with self.assertRaisesRegex(PermissionError, "No read permission"):
            proxy.read()
        with self.assertRaisesRegex(PermissionError, "No write permission"):
            proxy.write("x")
        with self.assertRaisesRegex(PermissionError, "Admin role required"):
            proxy.delete()

    def test_get_name_is_not_guarded(self):
        self.assertEqual(self.proxy().get_name(), "a.txt")


class TestProtectionProxyV2Pythonic(unittest.TestCase):
    def setUp(self):
        self.document = PYTHONIC.RealDocument("p.txt")

    def proxy(self, *roles):
        return PYTHONIC.ProtectedDocumentProxy(self.document, PYTHONIC.User("u", set(roles)))

    def test_guarded_methods_still_check_roles(self):
        proxy = self.proxy("reader")
        self.assertEqual(proxy.read(), "Document content for: p.txt")
        with self.assertRaises(PermissionError):
            proxy.write("x")
        with self.assertRaises(PermissionError):
            proxy.delete()

    def test_unguarded_attributes_are_delegated(self):
        proxy = self.proxy()
        self.assertEqual(proxy.get_name(), "p.txt")
        self.assertFalse(proxy.deleted)

    def test_delegation_exposes_real_document_state_after_admin_delete(self):
        # Pinned as current behavior: the 'deleted' flag is reachable through
        # __getattr__ without any role check.
        self.proxy("admin").delete()
        self.assertTrue(self.proxy().deleted)

    def test_missing_attribute_raises(self):
        with self.assertRaises(AttributeError):
            self.proxy("admin").no_such_attribute


if __name__ == "__main__":
    unittest.main()
