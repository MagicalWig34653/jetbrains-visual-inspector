<?php
// A page that compresses with its own callback instead of ob_gzhandler.
header('Content-Encoding: gzip');
ob_start(static fn (string $page): string => gzencode($page));
include __DIR__ . '/partials/settings.php';
include __DIR__ . '/partials/menu.php';
