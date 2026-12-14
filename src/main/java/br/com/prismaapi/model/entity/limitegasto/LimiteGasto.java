package br.com.prismaapi.model.entity.limitegasto;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "limites_gastos", schema = "prisma")
public class LimiteGasto {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "renda_ativa", nullable = false)
    private Boolean rendaAtiva;

    @Column(name = "percentual_renda", nullable = false)
    private Short percentualRenda;

    @Column(name = "costume_ativo", nullable = false)
    private Boolean costumeAtivo;

    @Column(name = "percentual_costume", nullable = false)
    private Short percentualCostume;

    @UpdateTimestamp
    @Column(name = "data_atualizacao", nullable = false)
    private OffsetDateTime dataAtualizacao;
}