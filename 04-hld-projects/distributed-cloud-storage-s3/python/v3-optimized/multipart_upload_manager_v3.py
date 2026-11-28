"""v3-optimized multipart upload manager.

Same protocol as v2 (initiate / upload_part / complete / abort, TTL sweep
with injectable clock). Completion routes through the v3 storage
service's put_object_internal, so a completed upload lands in the
partitioned metadata store (salted key) and emits a cross-region
replication event exactly like a plain PUT.
"""

from multipart_upload_manager_v2 import (  # noqa: F401  (re-exported)
    CompletedPart,
    MultipartUpload,
    MultipartUploadManager as _MultipartUploadManagerV2,
    Part,
)


class MultipartUploadManager(_MultipartUploadManagerV2):
    """v3 multipart manager: inherits the v2 protocol unchanged; the v3
    behavior comes from the storage service it is constructed with."""

    pass
