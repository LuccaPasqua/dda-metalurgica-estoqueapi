package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import br.org.sesisenai.estoqueapi.util.CnpjUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository productRepository;

    public SupplierService(
            SupplierRepository supplierRepository,
            StockMovementRepository stockMovementRepository,
            PurchaseRequestRepository purchaseRequestRepository,
            ProductRepository productRepository
    ) {
        this.supplierRepository = supplierRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public Supplier create(SupplierRequestDTO dto){
        // Normaliza antes de checar duplicidade: com e sem máscara são o mesmo CNPJ.
        String document = CnpjUtils.normalize(dto.document());

        if(document != null && supplierRepository.existsByDocument(document)){
            throw new BusinessRuleException("Já existe um fornecedor com o documento: "+ document);
        }

        Supplier supplier = new Supplier();
        supplier.setName(dto.name().trim());
        supplier.setDocument(document);
        supplier.setContact(dto.contact().trim());

        return supplierRepository.save(supplier);
    }

    @Transactional(readOnly = true)
    public List<Supplier> findAll() {
        return supplierRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Supplier findById(Long id){
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado com ID: "+ id));
    }

    @Transactional
    public Supplier update(Long id, SupplierRequestDTO dto){
        Supplier supplier = supplierRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Não foi possível encontrar fornecedor com ID: "+ id)
        );

        String document = CnpjUtils.normalize(dto.document());

        if(
                document != null &&
                !Objects.equals(document, supplier.getDocument()) &&
                supplierRepository.existsByDocumentAndIdNot(document, id)
        ){
            throw new BusinessRuleException("Já existe um outro fornecedor com o documento: "+ document);
        }

        supplier.setName(dto.name().trim());
        supplier.setDocument(document);
        supplier.setContact(dto.contact().trim());

        return supplierRepository.save(supplier);
    }

    @Transactional
    public void delete(Long id){
        Supplier supplier = supplierRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado com o ID: "+ id));

        if(stockMovementRepository.existsBySupplierId(id)){
            throw new BusinessRuleException("Não é possível excluir um fornecedor que está ligado a movimentações.");
        }

        if(purchaseRequestRepository.existsBySupplierId(id)){
            throw new BusinessRuleException("Não é possível excluir um fornecedor que está ligado a uma requisição de compra.");
        }

        long preferredIn = productRepository.countByPreferredSupplierId(id);
        if(preferredIn > 0){
            throw new BusinessRuleException("Não é possível excluir: este fornecedor é o preferencial de "
                    + preferredIn + " pastilha(s). Troque o fornecedor dessas pastilhas antes.");
        }

        supplierRepository.delete(supplier);
    }
}
