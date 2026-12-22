<?php $links = ['Home' => 'index.php', 'Shop' => 'shop.php']; ?>
<nav class="top">
  <?php foreach ($links as $title => $href) : ?>
    <a href="<?= $href ?>"><?= $title ?></a>
  <?php endforeach; ?>
</nav>
