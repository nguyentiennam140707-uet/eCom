package com.build.ecom.common.model;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho ItemFactory và Item hierarchy:
 * - Factory Method pattern tạo đúng subclass
 * - Polymorphism: calculateFee(), printInfo()
 * - Encapsulation: getters/setters hoạt động đúng
 */
class ItemFactoryTest {

    // ═══════════════════════════════════════════════════════
    // TEST: Factory tạo Electronics
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory tạo Electronics item đúng type")
    void testCreateElectronics() {
        Electronics e = ItemFactory.createElectronics(
                "Laptop Dell", "Core i7", "Electronics", 15000000, 1, "Dell", 24);

        assertNotNull(e);
        assertEquals("ELECTRONICS", e.getItemType());
        assertEquals("Laptop Dell", e.getName());
        assertEquals("Dell", e.getBrand());
        assertEquals(24, e.getWarrantyMonths());
        assertEquals(15000000, e.getBasePrice(), 0.01);
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Factory tạo Art
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory tạo Art item đúng type")
    void testCreateArt() {
        Art a = ItemFactory.createArt(
                "Mona Lisa Copy", "Oil on canvas", "Art", 5000000, 1, "Leonardo", "Sơn dầu");

        assertNotNull(a);
        assertEquals("ART", a.getItemType());
        assertEquals("Leonardo", a.getArtist());
        assertEquals("Sơn dầu", a.getMedium());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Factory tạo Vehicle
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory tạo Vehicle item đúng type")
    void testCreateVehicle() {
        Vehicle v = ItemFactory.createVehicle(
                "Toyota Camry 2020", "Sedan", "Xe cộ", 800000000, 1, "Toyota", "Camry", 2020);

        assertNotNull(v);
        assertEquals("VEHICLE", v.getItemType());
        assertEquals("Toyota", v.getMake());
        assertEquals("Camry", v.getModel());
        assertEquals(2020, v.getYear());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Polymorphism - calculateFee() khác nhau theo type
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Polymorphism: calculateFee() trả về % khác nhau cho mỗi type")
    void testCalculateFee_Polymorphism() {
        double price = 10000;

        Item electronics = ItemFactory.createItem("ELECTRONICS", "Phone", "", "", price, 1);
        Item art = ItemFactory.createItem("ART", "Painting", "", "", price, 1);
        Item vehicle = ItemFactory.createItem("VEHICLE", "Car", "", "", price, 1);

        // Electronics: 5%
        assertEquals(500.0, electronics.calculateFee(), 0.01, "Electronics fee = 5%");
        // Art: 8%
        assertEquals(800.0, art.calculateFee(), 0.01, "Art fee = 8%");
        // Vehicle: 3%
        assertEquals(300.0, vehicle.calculateFee(), 0.01, "Vehicle fee = 3%");
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Factory Method createItem(type, ...) - Polymorphism
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory Method: createItem trả về đúng subclass")
    void testCreateItem_ByType() {
        Item e = ItemFactory.createItem("ELECTRONICS", "TV", "", "", 1000, 1);
        Item a = ItemFactory.createItem("ART", "Sculpture", "", "", 1000, 1);
        Item v = ItemFactory.createItem("VEHICLE", "Bike", "", "", 1000, 1);

        assertTrue(e instanceof Electronics);
        assertTrue(a instanceof Art);
        assertTrue(v instanceof Vehicle);
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Factory Method - invalid type throw exception
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory Method: type không hợp lệ throw IllegalArgumentException")
    void testCreateItem_InvalidType() {
        assertThrows(IllegalArgumentException.class,
                () -> ItemFactory.createItem("FOOD", "Pizza", "", "", 100, 1));
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Factory Method - null type throw exception
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Factory Method: null type throw IllegalArgumentException")
    void testCreateItem_NullType() {
        assertThrows(IllegalArgumentException.class,
                () -> ItemFactory.createItem(null, "", "", "", 0, 1));
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Encapsulation - getters/setters
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Encapsulation: getters/setters hoạt động đúng")
    void testEncapsulation() {
        Electronics e = new Electronics();
        e.setName("iPhone");
        e.setDescription("Smartphone");
        e.setCategory("Electronics");
        e.setBasePrice(20000000);
        e.setSellerId(1);
        e.setBrand("Apple");
        e.setWarrantyMonths(12);
        e.setCondition("New");

        assertEquals("iPhone", e.getName());
        assertEquals("Smartphone", e.getDescription());
        assertEquals("Electronics", e.getCategory());
        assertEquals(20000000, e.getBasePrice(), 0.01);
        assertEquals(1, e.getSellerId());
        assertEquals("Apple", e.getBrand());
        assertEquals(12, e.getWarrantyMonths());
        assertEquals("New", e.getCondition());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: Inheritance - Item là abstract, Entity là superclass
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("Inheritance: Item kế thừa Entity, Electronics kế thừa Item")
    void testInheritance() {
        Electronics e = ItemFactory.createElectronics("Test", "", "", 100, 1, "", 0);

        assertTrue(e instanceof Entity, "Electronics IS-A Entity");
        assertTrue(e instanceof Item, "Electronics IS-A Item");
        assertTrue(e instanceof Electronics, "Electronics IS-A Electronics");

        // Entity method
        e.setId(42);
        assertEquals(42, e.getId());

        // Item abstract method
        assertNotNull(e.printInfo());
        assertNotNull(e.getEmoji());
    }

    // ═══════════════════════════════════════════════════════
    // TEST: BidTransaction creation
    // ═══════════════════════════════════════════════════════
    @Test
    @DisplayName("BidTransaction: tạo và kiểm tra fields")
    void testBidTransaction() {
        BidTransaction bt = new BidTransaction(1, 10, "Alice", 5000.0);

        assertEquals(1, bt.getAuctionId());
        assertEquals(10, bt.getBidderId());
        assertEquals("Alice", bt.getBidderName());
        assertEquals(5000.0, bt.getAmount(), 0.01);
        assertFalse(bt.isWinning());
        assertNotNull(bt.getBidTime());

        bt.setWinning(true);
        assertTrue(bt.isWinning());
        assertTrue(bt.toString().contains("WINNING"));
    }
}