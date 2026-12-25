<?php
$products = ['Tea', 'Coffee', 'Cocoa'];
$level = 2;
$note = 'closing tag ?> inside a string';
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <title>Shop</title>
  <link rel="stylesheet" href="css/shop.css">
  <style>
    .hero { padding: 12px; border: 1px solid #c9d6ea; }
    .hero h1, .hero .lead { color: #1d4f91; }
  </style>
</head>
<body>
<?php include __DIR__ . '/partials/menu.php'; ?>
<div class="hero">
  <h1>Shop</h1>
  <p class="lead" style="margin: 0 0 8px">Fresh <?= strtolower(implode(', ', $products)) ?></p>
</div>
<ul class="products">
<?php foreach ($products as $i => $name): ?>
  <li<?php if ($i === 1) echo ' class="active"'; ?>><span class="name"><?= $name ?></span></li>
<?php endforeach; ?>
</ul>
<h<?= $level ?> class="sub">Level heading</h<?= $level ?>>
<?php if (count($products) > 2): ?>
  <p class="many">Many products</p>
<?php else: ?>
  <p class="few">Few products</p>
<?php endif; ?>
<div <?php if ($level > 1): ?>class="box wide"<?php endif; ?>>Conditional attributes</div>
<input class="qty" value="<?= $level ?>"/>
<?php echo '<em class="echoed">built in PHP</em>'; ?>
<script src="js/shop.js" defer></script>
</body>
</html>
