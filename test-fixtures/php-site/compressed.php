<?php
// A page compressed by its own buffer: the include without markup still has to be named.
ob_start('ob_gzhandler');
include __DIR__ . '/partials/settings.php';
include __DIR__ . '/partials/menu.php';
