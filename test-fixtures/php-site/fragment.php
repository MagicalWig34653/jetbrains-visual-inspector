<?php
// A JSON answer built from markup, without a Content-Type header: it must stay valid JSON.
ob_start();
include __DIR__ . '/partials/menu.php';
echo json_encode(['html' => ob_get_clean()]);
