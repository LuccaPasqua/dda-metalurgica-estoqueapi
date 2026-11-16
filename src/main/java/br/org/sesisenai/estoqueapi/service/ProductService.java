package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.ProductRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ManufacturerRepository;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.*;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AlertService alertService;

    public ProductService(
        ProductRepository productRepository, 
        ManufacturerRepository manufacturerRepository, 
        PurchaseRequestRepository purchaseRequestRepository, StockMovementRepository stockMovementRepository,
        AlertService alertService
    ){
        this.productRepository = productRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.alertService = alertService;
    }


    @Transactional
    public Product create(ProductRequestDTO dto){
        // Validar se já existe um produto com esse código
        if(productRepository.existsByCode(dto.code())){
            throw new IllegalArgumentException("Já existe um produto com o código: " + dto.code());
        }

        // Validar se Manufacturer existe
        Manufacturer manufacturer = manufacturerRepository.findById(dto.manufacturerId()).orElseThrow(() -> new ResourceNotFoundException("Fabricante não encontrado com o ID: " + dto.manufacturerId()));

        Product product = new Product();
        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCode(dto.code());
        product.setUnitOfMeasurement(dto.unitOfMeasurement());
        product.setUnitCost(dto.unitCost());
        product.setMinStockLevel(dto.minStockLevel());
        product.setManufacturer(manufacturer);
        product.setCurrentQuantity(BigDecimal.ZERO);

        Product savedProduct = productRepository.save(product);

        return savedProduct;
    }

    @Transactional(readOnly = true)
    public List<Product> findAll(){
        List<Product> productList = productRepository.findAllByOrderByCreatedAt();

        return productList;
    }

    @Transactional(readOnly = true)
    public Product findById(Long id){
        Product product = productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o ID:"+ id ));

        return product;
    }

    @Transactional(readOnly = true)
    public Product findByCode(String code){
        Product product = productRepository.findByCode(code).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o código: "+ code));

        return product;
    }

    @Transactional(readOnly = true)
    public List<Product> findAllByName(String name){
        List<Product> productList = productRepository.findByNameContainingIgnoreCase(name);

        return productList;
    }

    @Transactional(readOnly = true)
    public List<Product> search(String term){
        if(term == null || term.isBlank()){
            return findAll();
        }
        return productRepository.search(term.trim());
    }

    @Transactional
    public Product update(Long id, ProductRequestDTO dto){
        Product product = productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com o ID: " + id));


        //Validação: se alterou o código, garantir que outro produto não usa o mesmo código
        if(!product.getCode().equals(dto.code()) && productRepository.existsByCodeAndIdNot(dto.code(), id)) {
            throw new IllegalArgumentException("Já existe outro produto cadastrado com o código: "+ dto.code());
        }

        Manufacturer manufacturer = manufacturerRepository.findById(dto.manufacturerId()).orElseThrow(() -> new ResourceNotFoundException("Manufacturer não encontrado com ID: "+ dto.manufacturerId()));

        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCode(dto.code());
        product.setUnitOfMeasurement(dto.unitOfMeasurement());
        product.setUnitCost(dto.unitCost());
        product.setManufacturer(manufacturer);
        product.setMinStockLevel(dto.minStockLevel());

        alertService.processStockLevel(product);
   

        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id){
        // Validar se produto existe
        Product product = productRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Produto não encontrado com ID: "+ id));

        // Validar se não tem nenhum purchase request com esse product
        if(purchaseRequestRepository.existsByProductId(id)){
            throw new IllegalArgumentException("Não é possível excluir o produto id: "+ id +". Existe uma requisição de compra com esse produto");
        }

        if(stockMovementRepository.existsByProductId(id)){
            throw new IllegalArgumentException("Não é possível excluir o produto id: "+ id +". Existe um movimento no estoque com esse produto");
        }
        productRepository.delete(product);

    }




//    private ProductResponseDTO toResponseDTO(Product product){
//        return new ProductResponseDTO(
//            product.getId(),
//            product.getName(),
//            product.getDescription(),
//            product.getCode(),
//            product.getUnitOfMeasurement(),
//            product.getUnitCost(),
//            product.getMinStockLevel(),
//            product.getManufacturer() != null ? product.getManufacturer().getName() : null,
//            product.getCreatedAt()
//        );
//    }

}
