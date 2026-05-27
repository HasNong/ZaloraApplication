<?php
require 'c:/xampp/htdocs/ZaloraWebsite/config/db.php';
$variants = $database->getReference('product_variant')->getValue();
$products = $database->getReference('product')->getValue();

foreach ($variants as $vk => $vv) {
    if (stripos($vv['PVar_Color'] ?? '', 'Midnight Black') !== false && ($vv['PVar_Size'] ?? '') == 'M') {
        $pId = $vv['Prod_Id'] ?? '';
        echo "Variant key: $vk\n";
        echo "Variant data: " . json_encode($vv, JSON_PRETTY_PRINT) . "\n";
        
        // Find matching product
        foreach ($products as $pk => $pv) {
            if (($pv['Prod_Id'] ?? '') == $pId) {
                echo "Matching Product key: $pk\n";
                echo "Product data: " . json_encode($pv, JSON_PRETTY_PRINT) . "\n\n";
            }
        }
    }
}
?>
