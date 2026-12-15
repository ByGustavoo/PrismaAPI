package br.com.prismaapi.repository.meta;

import br.com.prismaapi.enums.SituacaoMeta;
import br.com.prismaapi.model.entity.meta.Meta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface MetaRepository extends JpaRepository<Meta, UUID>, JpaSpecificationExecutor<Meta> {

    List<Meta> findBySituacaoAndDataAtualizacaoBetweenOrderByDataAtualizacaoAsc(SituacaoMeta situacao, OffsetDateTime inicio, OffsetDateTime fim);
}