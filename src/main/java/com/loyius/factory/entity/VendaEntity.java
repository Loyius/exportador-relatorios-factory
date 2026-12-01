package com.loyius.factory.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "venda")
public class VendaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String produto;
    private int quantidade;
    private BigDecimal valorUnitario;
    private LocalDate dataVenda;
    private String vendedor;

    protected VendaEntity() {
    }

    public VendaEntity(String produto, int quantidade, BigDecimal valorUnitario, LocalDate dataVenda, String vendedor) {
        this.produto = produto;
        this.quantidade = quantidade;
        this.valorUnitario = valorUnitario;
        this.dataVenda = dataVenda;
        this.vendedor = vendedor;
    }

    public Long getId() {
        return id;
    }

    public String getProduto() {
        return produto;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    public LocalDate getDataVenda() {
        return dataVenda;
    }

    public String getVendedor() {
        return vendedor;
    }
}
