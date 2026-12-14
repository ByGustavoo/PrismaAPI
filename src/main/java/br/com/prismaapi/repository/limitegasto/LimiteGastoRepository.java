package br.com.prismaapi.repository.limitegasto;

import br.com.prismaapi.model.entity.limitegasto.LimiteGasto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LimiteGastoRepository extends JpaRepository<LimiteGasto, UUID> {

    Optional<LimiteGasto> findFirstByOrderByDataAtualizacaoAsc();
}