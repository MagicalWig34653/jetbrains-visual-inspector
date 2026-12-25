<?php
// A page whose own output buffer is never closed: the comment still belongs after its content.
ob_start();
include __DIR__ . '/partials/menu.php';
