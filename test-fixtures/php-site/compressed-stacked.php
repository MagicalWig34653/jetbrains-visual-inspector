<?php
// A compressed page that leaves an empty buffer open above the compressing one.
ob_start('ob_gzhandler');
include __DIR__ . '/partials/settings.php';
include __DIR__ . '/partials/menu.php';
ob_start();
