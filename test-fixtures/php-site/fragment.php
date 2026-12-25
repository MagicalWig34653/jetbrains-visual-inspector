<?php
// A JSON answer built from markup, without a Content-Type header: it must stay valid JSON.
if (isset($_GET['gz'])) {
    ob_start('ob_gzhandler');
}
ob_start();
include __DIR__ . '/partials/menu.php';
echo json_encode(['html' => ob_get_clean()]);
