package br.org.sesisenai.estoqueapi.config;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.ManufacturerRepository;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import br.org.sesisenai.estoqueapi.service.PurchaseRequestService;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Popula um banco vazio com dados realistas para demonstração (SEED_DEMO_DATA=true).
// As movimentações passam pelo StockMovementService, então saldo, alertas e notificações ficam
// coerentes; depois as datas são espalhadas pelos últimos 60 dias para os relatórios terem histórico.
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@ConditionalOnProperty(name = "app.seed.demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final int HISTORY_DAYS = 60;
    private static final int RESTOCK_DAY = 30;
    private static final int CONSUMPTION_EVENTS = 12;

    private final UserRepository userRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StockMovementService stockMovementService;
    private final PurchaseRequestService purchaseRequestService;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final String demoPassword;

    public DemoDataSeeder(
            UserRepository userRepository,
            ManufacturerRepository manufacturerRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            StockMovementService stockMovementService,
            PurchaseRequestService purchaseRequestService,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate,
            @Value("${app.seed.demo-password:}") String demoPassword
    ) {
        this.userRepository = userRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.stockMovementService = stockMovementService;
        this.purchaseRequestService = purchaseRequestService;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            logger.info("Dados de demonstração não criados: o banco já tem produtos.");
            return;
        }

        User admin = userRepository.findByRoleInAndDeactivatedAtIsNull(List.of(RoleUser.ADMIN)).stream()
                .findFirst()
                .orElse(null);
        if (admin == null) {
            logger.warn("Dados de demonstração não criados: configure ADMIN_EMAIL/ADMIN_PASSWORD para existir um administrador.");
            return;
        }

        User operator = createDemoUsers(admin);
        LocalDateTime now = LocalDateTime.now();

        Map<String, Manufacturer> manufacturers = Map.of(
                "SANDVIK", manufacturer("Sandvik Coromant", null, "www.sandvik.coromant.com"),
                "KENNAMETAL", manufacturer("Kennametal", null, "www.kennametal.com"),
                "WALTER", manufacturer("Walter Tools", null, "www.walter-tools.com"),
                "ISCAR", manufacturer("ISCAR", null, "www.iscar.com.br")
        );

        Map<String, Supplier> suppliers = Map.of(
                "CORTE_SUL", supplier("Distribuidora Corte Sul", "11222333000181", "vendas@cortesul.com.br · (48) 3322-1100"),
                "FERRAMENTAS_SC", supplier("Ferramentas SC Ltda", "12345678000195", "pedidos@ferramentasc.com.br · (48) 3311-2200"),
                "USINAGEM", supplier("Usinagem & Cia", "45789123000191", "compras@usinagemecia.com.br · (48) 3300-4455"),
                "METAL_TEC", supplier("Metal Tec Distribuidora", "12ABC34501DE35", "contato@metaltec.com.br · (47) 3288-9900")
        );

        // Situação final planejada: fator do saldo final em relação ao mínimo.
        // < 1 termina crítico, entre 1 e 1,2 em atenção, acima disso ok.
        List<ProductSeed> seeds = List.of(
                new ProductSeed("CNMG 120408", "Pastilha torneamento externo ISO P", "Classe GC4325, quebra-cavaco PM, aço carbono",
                        "SANDVIK", "CORTE_SUL", "67.76", 20, 0.45),
                new ProductSeed("WNMG 080408", "Pastilha torneamento neutro ISO M", "Classe KCM15, aço inoxidável",
                        "KENNAMETAL", "CORTE_SUL", "58.90", 15, 0.30),
                new ProductSeed("APMT 160408", "Pastilha fresamento plano", "Classe WSP45, fresa de topo 90°",
                        "WALTER", "FERRAMENTAS_SC", "42.50", 25, 0.90),
                new ProductSeed("SNMG 090308", "Pastilha torneamento ISO K cerâmica", "Cerâmica IS35, ferro fundido",
                        "ISCAR", "USINAGEM", "71.30", 25, 1.12),
                new ProductSeed("DCMT 070204", "Pastilha torneamento fino ISO P+M", "Classe GC1125, acabamento",
                        "SANDVIK", "METAL_TEC", "39.90", 10, 1.80),
                new ProductSeed("TCMT 110204", "Pastilha torneamento interno", "Classe KC5010, mandrilamento",
                        "KENNAMETAL", "METAL_TEC", "36.40", 15, 1.15),
                new ProductSeed("VBMT 160404", "Pastilha perfilamento ISO P", "Classe WPP10S, perfis e copiagem",
                        "WALTER", "FERRAMENTAS_SC", "48.70", 12, 2.20),
                new ProductSeed("CCMT 09T304", "Pastilha torneamento de acabamento", "Classe GC4315, passe leve",
                        "SANDVIK", "CORTE_SUL", "33.20", 20, 1.60),
                new ProductSeed("TNMG 160408", "Pastilha torneamento desbaste ISO P", "Classe IC8250, desbaste pesado",
                        "ISCAR", "USINAGEM", "45.10", 18, 2.00),
                new ProductSeed("SPMG 090408", "Pastilha para broca de pastilha intercambiável", "Classe KCU25, furação",
                        "KENNAMETAL", null, "52.80", 10, 1.40)
        );

        List<Product> products = new ArrayList<>();
        for (ProductSeed seed : seeds) {
            Product product = createProduct(seed, manufacturers, suppliers);
            products.add(product);
            backdate("product", product.getId(), now.minusDays(HISTORY_DAYS + 1L));
            simulateHistory(product, seed, admin, operator, suppliers, now);
        }

        createOpenPurchases(products, suppliers, admin, now);

        logger.info("Dados de demonstração criados: {} pastilhas, {} movimentações.",
                products.size(), stockMovementRepository.count());
    }

    private User createDemoUsers(User admin) {
        if (!StringUtils.hasText(demoPassword)) {
            return admin;
        }
        demoUser("Gestor de Produção", "gestor@dda.local", RoleUser.MANAGER);
        return demoUser("Operador de Usinagem", "operador@dda.local", RoleUser.OPERATOR);
    }

    private User demoUser(String name, String email, RoleUser role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setRole(role);
            user.setPasswordHash(passwordEncoder.encode(demoPassword));
            logger.info("Usuário de demonstração criado: {} ({})", email, role);
            return userRepository.save(user);
        });
    }

    private Manufacturer manufacturer(String name, String document, String contact) {
        Manufacturer manufacturer = new Manufacturer();
        manufacturer.setName(name);
        manufacturer.setDocument(document);
        manufacturer.setContact(contact);
        return manufacturerRepository.save(manufacturer);
    }

    private Supplier supplier(String name, String document, String contact) {
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setDocument(document);
        supplier.setContact(contact);
        return supplierRepository.save(supplier);
    }

    private Product createProduct(ProductSeed seed, Map<String, Manufacturer> manufacturers, Map<String, Supplier> suppliers) {
        Product product = new Product();
        product.setCode(seed.code());
        product.setName(seed.name());
        product.setDescription(seed.description());
        product.setUnitOfMeasurement("UN");
        product.setUnitCost(new BigDecimal(seed.unitCost()));
        product.setMinStockLevel(BigDecimal.valueOf(seed.minStock()));
        product.setManufacturer(manufacturers.get(seed.manufacturer()));
        product.setPreferredSupplier(seed.supplier() != null ? suppliers.get(seed.supplier()) : null);
        product.setCurrentQuantity(BigDecimal.ZERO);

        // Sem processStockLevel aqui: a compra inicial vem logo em seguida e evitaria só um alerta-relâmpago.
        return productRepository.save(product);
    }

    // Compra inicial (3× o mínimo), reposição no meio do período (2× o mínimo), consumo ao longo dos dias,
    // uma perda e um ajuste de inventário, terminando na situação planejada para a pastilha.
    private void simulateHistory(
            Product product, ProductSeed seed, User admin, User operator, Map<String, Supplier> suppliers, LocalDateTime now
    ) {
        int min = seed.minStock();
        int initial = min * 3;
        int restock = min * 2;
        int loss = Math.max(1, min / 10);
        int finalStock = (int) Math.round(min * seed.finalFactor());
        int consumption = initial + restock - loss - finalStock;

        Long supplierId = product.getPreferredSupplier() != null
                ? product.getPreferredSupplier().getId()
                : suppliers.get("FERRAMENTAS_SC").getId();

        movement(product, MovementType.IN, MotiveStockMovement.PURCHASE, initial, supplierId,
                "NF " + (41000 + product.getId()), admin, dayAt(now, HISTORY_DAYS, 8));

        int consumed = 0;
        for (int event = 1; event <= CONSUMPTION_EVENTS; event++) {
            int day = HISTORY_DAYS - (event * (HISTORY_DAYS - 2) / CONSUMPTION_EVENTS);

            if (event == CONSUMPTION_EVENTS / 2 + 1) {
                movement(product, MovementType.IN, MotiveStockMovement.PURCHASE, restock, supplierId,
                        "NF " + (42000 + product.getId()), admin, dayAt(now, RESTOCK_DAY, 9));
            }

            int quantity = event == CONSUMPTION_EVENTS
                    ? consumption - consumed
                    : consumption / CONSUMPTION_EVENTS;
            consumed += quantity;

            movement(product, MovementType.OUT, MotiveStockMovement.PRODUCTION_CONSUMPTION, quantity, null,
                    "OP " + (2026_1100 + event * 7 + product.getId()), event % 2 == 0 ? operator : admin,
                    dayAt(now, day, 10 + (event % 6)));

            if (event == 4) {
                movement(product, MovementType.OUT, MotiveStockMovement.LOSS, loss, null,
                        "Quebra no torno CNC 0" + (1 + product.getId() % 4), operator, dayAt(now, day, 15));
            }
        }

        if (product.getId() % 3 == 0) {
            // Ajuste de inventário: conferência física encontrou uma unidade a mais e outra a menos.
            movement(product, MovementType.IN, MotiveStockMovement.INVENTORY_ADJUSTMENT, 1, null,
                    "Inventário mensal", admin, dayAt(now, 15, 17));
            movement(product, MovementType.OUT, MotiveStockMovement.INVENTORY_ADJUSTMENT, 1, null,
                    "Inventário mensal", admin, dayAt(now, 15, 17));
        }
    }

    // Uma compra já recebida (mostra o fluxo completo), uma aprovada e uma pendente para itens críticos.
    private void createOpenPurchases(List<Product> products, Map<String, Supplier> suppliers, User admin, LocalDateTime now) {
        Product approved = products.get(0);
        Product pending = products.get(1);
        Product received = products.get(4);

        PurchaseRequest receivedRequest = purchaseRequestService.create(new PurchaseRequestRequestDTO(
                received.getId(), suppliers.get("METAL_TEC").getId(), BigDecimal.valueOf(10)), admin);
        purchaseRequestService.approve(receivedRequest.getId());
        purchaseRequestService.receiveItem(receivedRequest.getId(), admin);
        backdate("purchase_request", receivedRequest.getId(), dayAt(now, 6, 9));
        stockMovementRepository.findByPurchaseRequestIdOrderByCreatedAtDesc(receivedRequest.getId())
                .forEach(movement -> backdate("stock_movement", movement.getId(), dayAt(now, 3, 14)));

        PurchaseRequest approvedRequest = purchaseRequestService.create(new PurchaseRequestRequestDTO(
                approved.getId(), suppliers.get("CORTE_SUL").getId(), BigDecimal.valueOf(20)), admin);
        purchaseRequestService.approve(approvedRequest.getId());
        backdate("purchase_request", approvedRequest.getId(), dayAt(now, 2, 11));

        PurchaseRequest pendingRequest = purchaseRequestService.create(new PurchaseRequestRequestDTO(
                pending.getId(), suppliers.get("CORTE_SUL").getId(), BigDecimal.valueOf(15)), admin);
        backdate("purchase_request", pendingRequest.getId(), dayAt(now, 1, 16));
    }

    private void movement(
            Product product, MovementType type, MotiveStockMovement motive, int quantity,
            Long supplierId, String reference, User user, LocalDateTime when
    ) {
        if (quantity <= 0) {
            return;
        }
        StockMovement movement = stockMovementService.create(new StockMovementRequestDTO(
                product.getId(),
                type == MovementType.IN && motive == MotiveStockMovement.PURCHASE ? supplierId : null,
                null,
                type,
                motive,
                reference,
                BigDecimal.valueOf(quantity)
        ), user);
        backdate("stock_movement", movement.getId(), when);
    }

    // created_at não é atualizável pelo JPA (@CreatedDate, updatable = false): ajuste direto no banco.
    private void backdate(String table, Long id, LocalDateTime when) {
        jdbcTemplate.update("UPDATE " + table + " SET created_at = ? WHERE id = ?", Timestamp.valueOf(when), id);
    }

    private static LocalDateTime dayAt(LocalDateTime now, int daysAgo, int hour) {
        return now.toLocalDate().minusDays(daysAgo).atTime(LocalTime.of(hour, (int) (daysAgo * 7 % 60)));
    }

    private record ProductSeed(
            String code,
            String name,
            String description,
            String manufacturer,
            String supplier,
            String unitCost,
            int minStock,
            double finalFactor
    ) {
    }
}
