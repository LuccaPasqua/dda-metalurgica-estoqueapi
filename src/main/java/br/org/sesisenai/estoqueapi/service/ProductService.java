package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.dto.ProductRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ManufacturerRepository;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.ProductSpecs;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.*;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AlertService alertService;

    public ProductService(
        ProductRepository productRepository, 
        ManufacturerRepository manufacturerRepository, 
        SupplierRepository supplierRepository,
        PurchaseRequestRepository purchaseRequestRepository,
        StockMovementRepository stockMovementRepository,
        AlertService alertService
    ){
        this.productRepository = productRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.supplierRepository = supplierRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.alertService = alertService;
    }

    @Transactional
    public Product create(ProductRequestDTO dto){
        String code = dto.code().trim();

        if(productRepository.existsByCode(code)){
            throw new BusinessRuleException("Já existe um produto com o código: " + code);
        }

        Product product = new Product();
        applyDto(product, dto, code);
        product.setCurrentQuantity(BigDecimal.ZERO);

        Product savedProduct = productRepository.save(product);

        // Pastilha nova nasce com saldo zero: se já tiver mínimo, entra em alerta desde o cadastro.
        alertService.processStockLevel(savedProduct);

        return savedProduct;
    }

    @Transactional(readOnly = true)
    public Page<Product> findAll(int page, int size){
        size = Math.min(Math.max(size, 1), 100);

        PageRequest pageable = PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return productRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id){
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o ID: "+ id ));
    }

    @Transactional(readOnly = true)
    public Product findByCode(String code){
        return productRepository.findByCode(code).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o código: "+ code));
    }

    @Transactional(readOnly = true)
    public List<Product> findAllByName(String name){
        return productRepository.findByNameContainingIgnoreCase(name);
    }




    @Transactional(readOnly = true)
    public Page<Product> search(ProductFilter filter, int page, int size){
        size = Math.min(Math.max(size, 1), 100);
        // Ordem alfabética, como a busca antiga (é a lista que aparece nos campos de seleção do frontend).
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, Sort.by("name"));

        return productRepository.findAll(toSpecification(filter), pageable);
    }

    private Specification<Product> toSpecification(ProductFilter filter){
        return Specification
            .where(ProductSpecs.matchesTerm(filter.q()))
            .and(ProductSpecs.hasId(filter.id()))
            .and(ProductSpecs.nameContains(filter.name()))
            .and(ProductSpecs.descriptionContains(filter.description()))
            .and(ProductSpecs.hasCode(filter.code()))
            .and(ProductSpecs.hasUnitOfMeasurement(filter.unitOfMeasurement()))
            .and(ProductSpecs.hasUnitCost(filter.unitCost()))
            .and(ProductSpecs.hasMinStockLevel(filter.minStockLevel()));
    }






    @Transactional
    public Product update(Long id, ProductRequestDTO dto){
        Product product = productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o ID: " + id));
        String code = dto.code().trim();

        // Se alterou o código, garante que outro produto não usa o mesmo código
        if(!product.getCode().equals(code) && productRepository.existsByCodeAndIdNot(code, id)) {
            throw new BusinessRuleException("Já existe outro produto cadastrado com o código: "+ code);
        }

        applyDto(product, dto, code);

        // O mínimo pode ter mudado: reavalia o alerta na hora, sem esperar a próxima movimentação.
        alertService.processStockLevel(product);

        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id){
        Product product = productRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Produto não encontrado com ID: "+ id));

        if(purchaseRequestRepository.existsByProductId(id)){
            throw new BusinessRuleException("Não é possível excluir o produto id: "+ id +". Existe uma requisição de compra com esse produto");
        }

        if(stockMovementRepository.existsByProductId(id)){
            throw new BusinessRuleException("Não é possível excluir o produto id: "+ id +". Existe um movimento no estoque com esse produto");
        }

        // Sem movimentações nem compras, os alertas do produto não têm valor histórico.
        alertService.deleteAllForProduct(id);
        productRepository.delete(product);
    }

    private void applyDto(Product product, ProductRequestDTO dto, String code) {
        Manufacturer manufacturer = manufacturerRepository.findById(dto.manufacturerId())
                .orElseThrow(() -> new ResourceNotFoundException("Fabricante não encontrado com o ID: " + dto.manufacturerId()));

        Supplier preferredSupplier = null;
        if (dto.preferredSupplierId() != null) {
            preferredSupplier = supplierRepository.findById(dto.preferredSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado com o ID: " + dto.preferredSupplierId()));
        }

        product.setName(dto.name().trim());
        product.setDescription(dto.description() != null && !dto.description().isBlank() ? dto.description().trim() : null);
        product.setCode(code);
        product.setUnitOfMeasurement(dto.unitOfMeasurement().trim());
        product.setUnitCost(dto.unitCost());
        product.setMinStockLevel(dto.minStockLevel());
        product.setManufacturer(manufacturer);
        product.setPreferredSupplier(preferredSupplier);
    }



    public record ProductFilter(
        Long id,
        String name,
        String description,
        String code,
        String unitOfMeasurement,
        BigDecimal unitCost,
        BigDecimal minStockLevel,
        String q
    ){}
}
