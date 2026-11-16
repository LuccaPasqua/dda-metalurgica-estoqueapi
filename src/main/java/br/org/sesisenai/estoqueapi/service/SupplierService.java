package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;

    public SupplierService(
            SupplierRepository supplierRepository,
            StockMovementRepository stockMovementRepository,
            PurchaseRequestRepository purchaseRequestRepository
    ) {
        this.supplierRepository = supplierRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
    }

    @Transactional
    public Supplier create(SupplierRequestDTO dto){
        if(
                StringUtils.hasText(dto.document()) &&
                supplierRepository.existsByDocument(dto.document())
        ){
            throw new IllegalArgumentException("Já existe um fornecedor com documento:"+ dto.document());
        }

        Supplier supplier = new Supplier();
        supplier.setName(dto.name());
        supplier.setDocument(normalizeDocument(dto.document()));
        supplier.setContact(dto.contact());

        return supplierRepository.save(supplier);
    }

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }

    public Supplier findById(Long id){
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado com ID: "+ id));
    }

    @Transactional
    public Supplier update(Long id, SupplierRequestDTO dto){
        Supplier supplier = supplierRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Não foi possível encontrar fornecedor com ID:"+ id)
        );

        if(
                !Objects.equals(dto.document(), supplier.getDocument()) &&
                StringUtils.hasText(dto.document()) &&
                supplierRepository.existsByDocumentAndIdNot(dto.document(), id)
        ){
            throw new IllegalArgumentException(
                "Já existe um outro fornecedor com o documento: "+ dto.document());
        }


        supplier.setName(dto.name());
        supplier.setDocument(normalizeDocument(dto.document()));
        supplier.setContact(dto.contact());

        return supplierRepository.save(supplier);
    }

    @Transactional
    public void delete(Long id){
        Supplier supplier = supplierRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Supplier não encontrado com o ID: "+ id));

        if(stockMovementRepository.existsBySupplierId(id)){
            throw new IllegalArgumentException("Não é possível excluir um fornecedor que está ligado a transações");
        }

        if(purchaseRequestRepository.existsBySupplierId(id)){
            throw new IllegalArgumentException("Não é possível excluir um fornecedor que está ligado a uma requisição de compra.");
        }


        supplierRepository.deleteById(supplier.getId());
    }

    private String normalizeDocument(String document){
        if(StringUtils.hasText(document)){
            return document.trim();
        }
        else{
            return null;
        }
    }
}
