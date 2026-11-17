package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.dto.ManufacturerRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ManufacturerRepository;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.*;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
public class ManufacturerService {

    final private ManufacturerRepository manufacturerRepository;
    final private ProductRepository productRepository;

    public ManufacturerService(ManufacturerRepository manufacturerRepository, ProductRepository productRepository) {
        this.manufacturerRepository = manufacturerRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<Manufacturer> findAll(){
        List<Manufacturer> manufacturerList = manufacturerRepository.findAll();

        return manufacturerList;
    }

    @Transactional
    public Manufacturer create(ManufacturerRequestDTO dto){
        if(
            StringUtils.hasText(dto.document()) &&
            manufacturerRepository.existsByDocument(dto.document())
        ){
            throw new BusinessRuleException("Já existe um fabricante(manufacturer) com esse documento: " + dto.document());
        }

        Manufacturer manufacturer = new Manufacturer();
        manufacturer.setName(dto.name());

        manufacturer.setDocument(normalizeDocument(dto.document()));

        manufacturer.setContact(dto.contact());

        Manufacturer savedManufacturer = manufacturerRepository.save(manufacturer);

        return savedManufacturer;
    }

    @Transactional(readOnly = true)
    public Manufacturer findById(Long id){
        Manufacturer manufacturer = manufacturerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fabricante(manufacturer) não encontrado com o ID: "+ id));

        return manufacturer;
    }

    @Transactional
    public Manufacturer update(Long id, ManufacturerRequestDTO dto){
        Manufacturer manufacturer = manufacturerRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Fabricante(manufacturer) não encontrado com o id: "+ id));

        // Se o id do "novo manufacturer" não for igual ao do antigo E existir outro manufacturer com o mesmo id:
        if(
                !Objects.equals(manufacturer.getDocument(), dto.document())
                && StringUtils.hasText(dto.document())
                && manufacturerRepository.existsByDocumentAndIdNot(dto.document(), id)
        ){
            throw new BusinessRuleException("Já existe outro fabricante(manufcturer) cadastrado com o documento: "+ dto.document());
        }

        manufacturer.setName(dto.name());
        manufacturer.setContact(dto.contact());
        manufacturer.setDocument(normalizeDocument(dto.document()));

        return manufacturerRepository.save(manufacturer);
    }

    @Transactional
    public void delete(Long id){
        Manufacturer manufacturer = manufacturerRepository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("Não existe nenhum fabricante(manufacturer) com id: " + id)
        );

        if(!productRepository.findAllByManufacturerId(id).isEmpty()){
            throw new BusinessRuleException("Não é possível deletar o fabricante(manufacturer) pois existem produtos desse fabricante");
        }

        manufacturerRepository.delete(manufacturer);
    }

    private String normalizeDocument(String document){
        if(StringUtils.hasText(document)){
            return document;
        }
        else{
            return null;
        }
    }
}
