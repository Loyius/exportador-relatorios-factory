package com.loyius.factory.service;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.entity.VendaEntity;
import com.loyius.factory.repository.VendaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VendaService {

    private final VendaRepository vendaRepository;

    public VendaService(VendaRepository vendaRepository) {
        this.vendaRepository = vendaRepository;
    }

    public VendaDTO cadastrar(VendaDTO venda) {
        VendaEntity salva = vendaRepository.save(toEntity(venda));
        return toDto(salva);
    }

    public List<VendaDTO> listarTodas() {
        return vendaRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    private VendaEntity toEntity(VendaDTO dto) {
        return new VendaEntity(dto.produto(), dto.quantidade(), dto.valorUnitario(), dto.dataVenda(), dto.vendedor());
    }

    private VendaDTO toDto(VendaEntity entity) {
        return new VendaDTO(entity.getProduto(), entity.getQuantidade(), entity.getValorUnitario(),
                entity.getDataVenda(), entity.getVendedor());
    }
}
