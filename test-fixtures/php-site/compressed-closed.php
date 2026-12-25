<?php
// A compressed page that closes its own buffer; the include after that still has to be named.
ob_start('ob_gzhandler');
include __DIR__ . '/partials/menu.php';
ob_end_flush();
include __DIR__ . '/partials/settings.php';
