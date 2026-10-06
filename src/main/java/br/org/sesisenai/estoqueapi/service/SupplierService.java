package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public Supplier create(SupplierRequestDTO dto){
        Supplier supplier = new Supplier();
        supplier.setName(dto.name());
        supplier.setDocument(dto.document());
        supplier.setContact(dto.contact());

        return supplierRepository.save(supplier);
    }

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }

    public Supplier findById(Long id){
        return supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Fornecedor não encontrado com ID: "+ id));
    }

    @Transactional
    public Supplier update(Long id, SupplierRequestDTO dto){
        Supplier supplier = findById(id);

        supplier.setName(dto.name());
        supplier.setDocument(dto.document());
        supplier.setContact(dto.contact());

        return supplierRepository.save(supplier);
    }

    @Transactional
    public void delete(Long id){
        Supplier supplier = supplierRepository.findById(id).isPresent() ? supplierRepository.findById(id).get() : null;
        supplierRepository.delete(supplier);
    }
}
