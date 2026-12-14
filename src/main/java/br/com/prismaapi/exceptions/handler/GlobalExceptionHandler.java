package br.com.prismaapi.exceptions.handler;

import br.com.prismaapi.exceptions.*;
import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.exceptions.dto.MethodArgumentNotValidResponseDTO;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Log4j2
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Set<String> CAMPO_AUSENTE = Set.of("NotNull", "NotBlank");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex, HttpServletRequest pHttpServletRequest) {

        var errors = errosPorCampo(ex);

        var response = new ErrorResponseDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Erro de Validação!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/validation-error",
                "A requisição contém dados inválidos!",
                errors
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Requisição Inválida!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/unreadable-message",
                "O corpo da requisição está malformado ou tem um valor em formato inválido!");

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Parâmetros Inválidos!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/invalid-parameters",
                "O parâmetro '" + ex.getName() + "' foi informado num formato inválido!");

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ErrorResponseDTO> handleRequisicaoInvalidaException(RequisicaoInvalidaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Requisição Inválida!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/invalid-request",
                ex.getMessage());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> handleIllegalArgumentException(IllegalArgumentException ex, HttpServletRequest pHttpServletRequest) {

        log.warn("Argumento inválido em {}", pHttpServletRequest.getRequestURI(), ex);

        var response = new ErrorResponseDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Requisição Inválida!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/illegal-argument",
                "A requisição contém dados inválidos!");

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(LancamentoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handleLancamentoNaoEncontradoException(LancamentoNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Lançamento não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/lancamento-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(ContaNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaNaoEncontradaException(ContaNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Conta não encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(CartaoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handleCartaoNaoEncontradoException(CartaoNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Cartão não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cartao-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(FaturaNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleFaturaNaoEncontradaException(FaturaNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Fatura não encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/fatura-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(CompraParceladaNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleCompraParceladaNaoEncontradaException(CompraParceladaNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Compra parcelada não encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/compra-parcelada-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(ParcelaNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleParcelaNaoEncontradaException(ParcelaNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Parcela não encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/parcela-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(PagamentoDeParcelaNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handlePagamentoDeParcelaNaoEncontradoException(PagamentoDeParcelaNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Pagamento de parcela não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/pagamento-de-parcela-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(PagamentoDeFaturaNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handlePagamentoDeFaturaNaoEncontradoException(PagamentoDeFaturaNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Pagamento de fatura não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/pagamento-de-fatura-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(InvestimentoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvestimentoNaoEncontradoException(InvestimentoNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Investimento não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/investimento-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(OrcamentoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrcamentoNaoEncontradoException(OrcamentoNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Orçamento não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/orcamento-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(RecorrenteNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleRecorrenteNaoEncontradaException(RecorrenteNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Recorrente Não Encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/recorrente-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(MetaNaoEncontradaException.class)
    public ResponseEntity<ErrorResponseDTO> handleMetaNaoEncontradaException(MetaNaoEncontradaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Meta não encontrada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/meta-nao-encontrada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(AvisoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> handleAvisoNaoEncontradoException(AvisoNaoEncontradoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Aviso não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/aviso-nao-encontrado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleEntityNotFoundException(EntityNotFoundException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Registro não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/entity-not-found",
                "Não foi possível localizar um registro com o ID informado!");

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNoResourceFoundException(NoResourceFoundException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.NOT_FOUND.value(),
                "Recurso não encontrado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/resource-not-found",
                "O endpoint informado não existe!");

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Método Não Permitido!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/method-not-allowed",
                "O método '" + ex.getMethod() + "' não é aceito neste endpoint!");

        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(response);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                "Formato não Suportado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/unsupported-media-type",
                "O corpo da requisição precisa ser enviado como application/json!");

        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(response);
    }

    @ExceptionHandler(ContaDuplicadaException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaDuplicadaException(ContaDuplicadaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Conta Duplicada!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-duplicada",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(ContaComHistoricoException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaComHistoricoException(ContaComHistoricoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Conta com Histórico!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-com-historico",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(ContaComCartaoVinculadoException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaComCartaoVinculadoException(ContaComCartaoVinculadoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Conta com Cartão Vinculado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-com-cartao-vinculado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(CartaoComHistoricoException.class)
    public ResponseEntity<ErrorResponseDTO> handleCartaoComHistoricoException(CartaoComHistoricoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Cartão com Histórico!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cartao-com-historico",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(OrcamentoDuplicadoException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrcamentoDuplicadoException(OrcamentoDuplicadoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Orçamento Duplicado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/orcamento-duplicado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(PrecoDuplicadoException.class)
    public ResponseEntity<ErrorResponseDTO> handlePrecoDuplicadoException(PrecoDuplicadoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Preço Duplicado!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/preco-duplicado",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(ParcelaJaPagaException.class)
    public ResponseEntity<ErrorResponseDTO> handleParcelaJaPagaException(ParcelaJaPagaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Parcela Já Paga!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/parcela-ja-paga",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(FaturaJaPagaException.class)
    public ResponseEntity<ErrorResponseDTO> handleFaturaJaPagaException(FaturaJaPagaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Fatura Já Paga!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/fatura-ja-paga",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(CartaoSemContaDePagamentoException.class)
    public ResponseEntity<ErrorResponseDTO> handleCartaoSemContaDePagamentoException(CartaoSemContaDePagamentoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Cartão Sem Conta de Pagamento!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cartao-sem-conta-de-pagamento",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(LancamentoDePagamentoDeParcelaException.class)
    public ResponseEntity<ErrorResponseDTO> handleLancamentoDePagamentoDeParcelaException(LancamentoDePagamentoDeParcelaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Lançamento de Pagamento de Parcela!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/lancamento-de-pagamento-de-parcela",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(LancamentoDeMovimentacaoDeInvestimentoException.class)
    public ResponseEntity<ErrorResponseDTO> handleLancamentoDeMovimentacaoDeInvestimentoException(LancamentoDeMovimentacaoDeInvestimentoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Lançamento de Movimentação de Investimento!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/lancamento-de-movimentacao-de-investimento",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrityViolationException(DataIntegrityViolationException ex, HttpServletRequest pHttpServletRequest) {

        log.warn("Conflito de integridade em {}", pHttpServletRequest.getRequestURI(), ex);

        var response = new ErrorResponseDTO(
                HttpStatus.CONFLICT.value(),
                "Conflito de Dados!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/data-integrity-violation",
                "A operação conflita com dados já gravados!");

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(OrigemInexistenteException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrigemInexistenteException(OrigemInexistenteException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Origem Inexistente!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/origem-inexistente",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(OrigemCartaoDeDebitoException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrigemCartaoDeDebitoException(OrigemCartaoDeDebitoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Cartão de Débito como Origem!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/origem-cartao-de-debito",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(OrigemDeReceitaInvalidaException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrigemDeReceitaInvalidaException(OrigemDeReceitaInvalidaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Origem de Receita Inválida!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/origem-de-receita-invalida",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(FormaIncompativelComOrigemException.class)
    public ResponseEntity<ErrorResponseDTO> handleFormaIncompativelComOrigemException(FormaIncompativelComOrigemException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Forma de Pagamento Incompatível!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/forma-incompativel-com-origem",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(LancamentoFuturoConcluidoException.class)
    public ResponseEntity<ErrorResponseDTO> handleLancamentoFuturoConcluidoException(LancamentoFuturoConcluidoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Lançamento Futuro Concluído!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/lancamento-futuro-concluido",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(ContaDestinoInexistenteException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaDestinoInexistenteException(ContaDestinoInexistenteException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Conta de Destino Inexistente!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-destino-inexistente",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(OrigemTransferenciaInvalidaException.class)
    public ResponseEntity<ErrorResponseDTO> handleOrigemTransferenciaInvalidaException(OrigemTransferenciaInvalidaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Origem da Transferência Inválida!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/origem-transferencia-invalida",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(ContaDestinoIgualOrigemException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaDestinoIgualOrigemException(ContaDestinoIgualOrigemException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Conta de Destino Igual à Origem!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-destino-igual-origem",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CategoriaInexistenteException.class)
    public ResponseEntity<ErrorResponseDTO> handleCategoriaInexistenteException(CategoriaInexistenteException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Categoria Inexistente!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/categoria-inexistente",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(ContaVinculadaInexistenteException.class)
    public ResponseEntity<ErrorResponseDTO> handleContaVinculadaInexistenteException(ContaVinculadaInexistenteException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Conta Vinculada Inexistente!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/conta-vinculada-inexistente",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CartaoInexistenteException.class)
    public ResponseEntity<ErrorResponseDTO> handleCartaoInexistenteException(CartaoInexistenteException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Cartão Inexistente!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cartao-inexistente",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CartaoNaoAceitaParcelamentoException.class)
    public ResponseEntity<ErrorResponseDTO> handleCartaoNaoAceitaParcelamentoException(CartaoNaoAceitaParcelamentoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Cartão Não Aceita Parcelamento!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cartao-nao-aceita-parcelamento",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(PrimeiroMesAnteriorACompraException.class)
    public ResponseEntity<ErrorResponseDTO> handlePrimeiroMesAnteriorACompraException(PrimeiroMesAnteriorACompraException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Primeira Parcela Antes da Compra!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/primeiro-mes-anterior-a-compra",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CategoriaDeReceitaException.class)
    public ResponseEntity<ErrorResponseDTO> handleCategoriaDeReceitaException(CategoriaDeReceitaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Categoria de Receita!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/categoria-de-receita",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CategoriaObrigatoriaException.class)
    public ResponseEntity<ErrorResponseDTO> handleCategoriaObrigatoriaException(CategoriaObrigatoriaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Categoria Obrigatória!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/categoria-obrigatoria",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CategoriaDeDespesaException.class)
    public ResponseEntity<ErrorResponseDTO> handleCategoriaDeDespesaException(CategoriaDeDespesaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Categoria de Despesa!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/categoria-de-despesa",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(DataAnteriorAoPrimeiroPrecoException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataAnteriorAoPrimeiroPrecoException(DataAnteriorAoPrimeiroPrecoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Data Anterior ao Primeiro Preço!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/data-anterior-ao-primeiro-preco",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(DataAnteriorAUltimaAtualizacaoException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataAnteriorAUltimaAtualizacaoException(DataAnteriorAUltimaAtualizacaoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Data Anterior à Última Atualização!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/data-anterior-a-ultima-atualizacao",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(ResgateMaiorQueSaldoException.class)
    public ResponseEntity<ErrorResponseDTO> handleResgateMaiorQueSaldoException(ResgateMaiorQueSaldoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Resgate Maior que o Saldo!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/resgate-maior-que-saldo",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CadastroDeAcaoPorValorException.class)
    public ResponseEntity<ErrorResponseDTO> handleCadastroDeAcaoPorValorException(CadastroDeAcaoPorValorException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Cadastro de Ação por Valor!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/cadastro-de-acao-por-valor",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(TrocaDeClasseDeAcaoException.class)
    public ResponseEntity<ErrorResponseDTO> handleTrocaDeClasseDeAcaoException(TrocaDeClasseDeAcaoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Troca de Classe de Ação!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/troca-de-classe-de-acao",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(MovimentacaoIncompativelComInvestimentoException.class)
    public ResponseEntity<ErrorResponseDTO> handleMovimentacaoIncompativelComInvestimentoException(MovimentacaoIncompativelComInvestimentoException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Movimentação Incompatível com o Investimento!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/movimentacao-incompativel-com-investimento",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(VendaMaiorQueQuantidadeException.class)
    public ResponseEntity<ErrorResponseDTO> handleVendaMaiorQueQuantidadeException(VendaMaiorQueQuantidadeException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Venda Maior que a Quantidade!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/venda-maior-que-quantidade",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(TaxasMaioresQueVendaException.class)
    public ResponseEntity<ErrorResponseDTO> handleTaxasMaioresQueVendaException(TaxasMaioresQueVendaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Taxas Maiores que a Venda!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/taxas-maiores-que-venda",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(CodigoDaAcaoObrigatorioException.class)
    public ResponseEntity<ErrorResponseDTO> handleCodigoDaAcaoObrigatorioException(CodigoDaAcaoObrigatorioException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Código da Ação Obrigatório!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/codigo-da-acao-obrigatorio",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(QuantidadeDeAcoesObrigatoriaException.class)
    public ResponseEntity<ErrorResponseDTO> handleQuantidadeDeAcoesObrigatoriaException(QuantidadeDeAcoesObrigatoriaException ex, HttpServletRequest pHttpServletRequest) {

        var response = new ErrorResponseDTO(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Quantidade de Ações Obrigatória!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/quantidade-de-acoes-obrigatoria",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleInternalServerErrorException(Exception ex, HttpServletRequest pHttpServletRequest) {

        log.error("Erro inesperado em {}", pHttpServletRequest.getRequestURI(), ex);

        var response = new ErrorResponseDTO(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Erro Interno no Servidor!",
                pHttpServletRequest.getRequestURI(),
                "/PrismaAPI/problems/internal-server-error",
                "Ocorreu um erro inesperado no servidor!");

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    private List<MethodArgumentNotValidResponseDTO> errosPorCampo(MethodArgumentNotValidException ex) {
        return ex.getFieldErrors()
                .stream()
                .collect(Collectors.toMap(FieldError::getField, Function.identity(), this::maisRelevante, LinkedHashMap::new))
                .values()
                .stream()
                .map(fieldError -> new MethodArgumentNotValidResponseDTO(
                        fieldError.getField(),
                        fieldError.getDefaultMessage()))
                .toList();
    }

    private FieldError maisRelevante(FieldError atual, FieldError outro) {
        return CAMPO_AUSENTE.contains(outro.getCode()) ? outro : atual;
    }
}