package Jogos;

import LogineMenus.BancoDeDados;
import LogineMenus.MenuJogos;
import LogineMenus.Partida;
import LogineMenus.Usuario;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.*;

enum Cor {
    BRANCA, PRETA;
    public Cor oposta() { return this == BRANCA ? PRETA : BRANCA; }
}

class Posicao {
    private final int linha;
    private final int coluna;

    public Posicao(int linha, int coluna) {
        this.linha = linha;
        this.coluna = coluna;
    }

    public int getLinha()  { return linha; }
    public int getColuna() { return coluna; }
    public boolean isValida() { return linha >= 0 && linha < 8 && coluna >= 0 && coluna < 8; }
    public Posicao deslocar(int deltaLinha, int deltaColuna) { return new Posicao(linha + deltaLinha, coluna + deltaColuna); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Posicao)) return false;
        Posicao outra = (Posicao) obj;
        return linha == outra.linha && coluna == outra.coluna;
    }

    @Override
    public int hashCode() { return 31 * linha + coluna; }
    @Override
    public String toString() { return "" + (char) ('a' + coluna) + (8 - linha); }
}

class Movimento {
    public enum Tipo { NORMAL, ROQUE_MENOR, ROQUE_MAIOR, EN_PASSANT, PROMOCAO }

    private final Posicao origem;
    private final Posicao destino;
    private final Tipo tipo;
    private final Peca pecaPromocao; 
    private Peca pecaMovida;
    private boolean pecaJaMoveuAntes;
    private Peca pecaCapturada;
    private Posicao posicaoCapturada;
    private Peca torreMovida;           
    private boolean torreJaMoveuAntes;  
    private Posicao alvoEnPassantAnterior;

    public Movimento(Posicao origem, Posicao destino, Tipo tipo) {
        this(origem, destino, tipo, null);
    }

    public Movimento(Posicao origem, Posicao destino, Tipo tipo, Peca pecaPromocao) {
        this.origem = origem;
        this.destino = destino;
        this.tipo = tipo;
        this.pecaPromocao = pecaPromocao;
    }

    public Posicao getOrigem()  { return origem; }
    public Posicao getDestino() { return destino; }
    public Tipo getTipo()       { return tipo; }
    public Peca getPecaPromocao() { return pecaPromocao; }
    public Peca getPecaMovida()          { return pecaMovida; }
    public boolean isPecaJaMoveuAntes()  { return pecaJaMoveuAntes; }
    public Peca getPecaCapturada()       { return pecaCapturada; }
    public Posicao getPosicaoCapturada() { return posicaoCapturada; }
    public Peca getTorreMovida()         { return torreMovida; }
    public boolean isTorreJaMoveuAntes() { return torreJaMoveuAntes; }
    public Posicao getAlvoEnPassantAnterior() { return alvoEnPassantAnterior; }

    void setPecaMovida(Peca p)          { this.pecaMovida = p; }
    void setPecaJaMoveuAntes(boolean v) { this.pecaJaMoveuAntes = v; }
    void setPecaCapturada(Peca p)       { this.pecaCapturada = p; }
    void setPosicaoCapturada(Posicao p) { this.posicaoCapturada = p; }
    void setTorreMovida(Peca p)         { this.torreMovida = p; }
    void setTorreJaMoveuAntes(boolean v){ this.torreJaMoveuAntes = v; }
    void setAlvoEnPassantAnterior(Posicao p) { this.alvoEnPassantAnterior = p; }
}

abstract class Peca {
    private final Cor cor;
    private boolean jaMoveu;

    protected Peca(Cor cor) { this.cor = cor; }

    public Cor getCor() { return cor; }
    public boolean jaMoveu() { return jaMoveu; }
    public void setJaMoveu(boolean jaMoveu) { this.jaMoveu = jaMoveu; }
    public boolean ehInimiga(Peca outra) { return outra != null && outra.getCor() != cor; }

    public abstract List<Movimento> movimentosPseudoLegais(Tabuleiro tabuleiro, Posicao origem);
    public abstract String getSimbolo();
}

abstract class PecaDeslizante extends Peca {
    protected PecaDeslizante(Cor cor) { super(cor); }
    protected abstract int[][] direcoes();

    @Override
    public List<Movimento> movimentosPseudoLegais(Tabuleiro tabuleiro, Posicao origem) {
        List<Movimento> movimentos = new ArrayList<>();
        for (int[] direcao : direcoes()) {
            Posicao alvo = origem.deslocar(direcao[0], direcao[1]);
            while (alvo.isValida()) {
                Peca noCaminho = tabuleiro.pecaEm(alvo);
                if (noCaminho == null) {
                    movimentos.add(new Movimento(origem, alvo, Movimento.Tipo.NORMAL));
                } else {
                    if (ehInimiga(noCaminho)) movimentos.add(new Movimento(origem, alvo, Movimento.Tipo.NORMAL));
                    break; 
                }
                alvo = alvo.deslocar(direcao[0], direcao[1]);
            }
        }
        return movimentos;
    }
}

class Peao extends Peca {
    public Peao(Cor cor) { super(cor); }
    private int direcao() { return getCor() == Cor.BRANCA ? -1 : 1; }
    private int linhaInicial() { return getCor() == Cor.BRANCA ? 6 : 1; }

    @Override
    public List<Movimento> movimentosPseudoLegais(Tabuleiro tabuleiro, Posicao origem) {
        List<Movimento> movimentos = new ArrayList<>();
        int direcao = direcao();

        Posicao umaCasa = origem.deslocar(direcao, 0);
        if (umaCasa.isValida() && tabuleiro.pecaEm(umaCasa) == null) {
            adicionar(movimentos, origem, umaCasa);
            if (origem.getLinha() == linhaInicial()) {
                Posicao duasCasas = origem.deslocar(2 * direcao, 0);
                if (tabuleiro.pecaEm(duasCasas) == null) movimentos.add(new Movimento(origem, duasCasas, Movimento.Tipo.NORMAL));
            }
        }
        for (int deltaColuna : new int[] {-1, 1}) {
            Posicao alvo = origem.deslocar(direcao, deltaColuna);
            if (!alvo.isValida()) continue;

            Peca noAlvo = tabuleiro.pecaEm(alvo);
            if (noAlvo != null && ehInimiga(noAlvo)) {
                adicionar(movimentos, origem, alvo); 
            } else if (noAlvo == null && alvo.equals(tabuleiro.getAlvoEnPassant())) {
                Peca peaoCapturado = tabuleiro.pecaEm(alvo.deslocar(-direcao, 0));
                if (peaoCapturado instanceof Peao && ehInimiga(peaoCapturado)) {
                    movimentos.add(new Movimento(origem, alvo, Movimento.Tipo.EN_PASSANT));
                }
            }
        }
        return movimentos;
    }

    private void adicionar(List<Movimento> movimentos, Posicao origem, Posicao destino) {
        boolean ultimaLinha = destino.getLinha() == 0 || destino.getLinha() == 7;
        if (ultimaLinha) {
            movimentos.add(new Movimento(origem, destino, Movimento.Tipo.PROMOCAO, new Rainha(getCor())));
            movimentos.add(new Movimento(origem, destino, Movimento.Tipo.PROMOCAO, new Torre(getCor())));
            movimentos.add(new Movimento(origem, destino, Movimento.Tipo.PROMOCAO, new Bispo(getCor())));
            movimentos.add(new Movimento(origem, destino, Movimento.Tipo.PROMOCAO, new Cavalo(getCor())));
        } else {
            movimentos.add(new Movimento(origem, destino, Movimento.Tipo.NORMAL));
        }
    }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♙️" : "♟️"; }
}

class Torre extends PecaDeslizante {
    private static final int[][] DIRECOES = { {-1, 0}, {1, 0}, {0, -1}, {0, 1} };
    public Torre(Cor cor) { super(cor); }
    @Override
    protected int[][] direcoes() { return DIRECOES; }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♖️" : "♜️"; }
}

class Cavalo extends Peca {
    public static final int[][] DESLOCAMENTOS = { {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1} };
    public Cavalo(Cor cor) { super(cor); }
    @Override
    public List<Movimento> movimentosPseudoLegais(Tabuleiro tabuleiro, Posicao origem) {
        List<Movimento> movimentos = new ArrayList<>();
        for (int[] d : DESLOCAMENTOS) {
            Posicao alvo = origem.deslocar(d[0], d[1]);
            if (!alvo.isValida()) continue;
            Peca noAlvo = tabuleiro.pecaEm(alvo);
            if (noAlvo == null || ehInimiga(noAlvo)) movimentos.add(new Movimento(origem, alvo, Movimento.Tipo.NORMAL));
        }
        return movimentos;
    }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♘" : "♞"; }
}

class Bispo extends PecaDeslizante {
    private static final int[][] DIRECOES = { {-1, -1}, {-1, 1}, {1, -1}, {1, 1} };
    public Bispo(Cor cor) { super(cor); }
    @Override
    protected int[][] direcoes() { return DIRECOES; }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♗" : "♝"; }
}

class Rainha extends PecaDeslizante {
    private static final int[][] DIRECOES = { {-1, -1}, {-1, 0}, {-1, 1}, { 0, -1}, { 0, 1}, { 1, -1}, { 1, 0}, { 1, 1} };
    public Rainha(Cor cor) { super(cor); }
    @Override
    protected int[][] direcoes() { return DIRECOES; }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♕" : "♛"; }
}

class Rei extends Peca {
    private static final int[][] DIRECOES = { {-1, -1}, {-1, 0}, {-1, 1}, { 0, -1}, { 0, 1}, { 1, -1}, { 1, 0}, { 1, 1} };
    public Rei(Cor cor) { super(cor); }

    @Override
    public List<Movimento> movimentosPseudoLegais(Tabuleiro tabuleiro, Posicao origem) {
        List<Movimento> movimentos = new ArrayList<>();
        for (int[] direcao : DIRECOES) {
            Posicao alvo = origem.deslocar(direcao[0], direcao[1]);
            if (!alvo.isValida()) continue;
            Peca noAlvo = tabuleiro.pecaEm(alvo);
            if (noAlvo == null || ehInimiga(noAlvo)) movimentos.add(new Movimento(origem, alvo, Movimento.Tipo.NORMAL));
        }
        if (!jaMoveu() && !tabuleiro.casaAtacada(origem, getCor().oposta())) {
            int linha = origem.getLinha();
            Cor inimiga = getCor().oposta();
            if (podeRoque(tabuleiro.pecaEm(new Posicao(linha, 7))) && tabuleiro.pecaEm(new Posicao(linha, 5)) == null
                    && tabuleiro.pecaEm(new Posicao(linha, 6)) == null && !tabuleiro.casaAtacada(new Posicao(linha, 5), inimiga)
                    && !tabuleiro.casaAtacada(new Posicao(linha, 6), inimiga)) {
                movimentos.add(new Movimento(origem, new Posicao(linha, 6), Movimento.Tipo.ROQUE_MENOR));
            }
            if (podeRoque(tabuleiro.pecaEm(new Posicao(linha, 0))) && tabuleiro.pecaEm(new Posicao(linha, 1)) == null
                    && tabuleiro.pecaEm(new Posicao(linha, 2)) == null && tabuleiro.pecaEm(new Posicao(linha, 3)) == null
                    && !tabuleiro.casaAtacada(new Posicao(linha, 3), inimiga) && !tabuleiro.casaAtacada(new Posicao(linha, 2), inimiga)) {
                movimentos.add(new Movimento(origem, new Posicao(linha, 2), Movimento.Tipo.ROQUE_MAIOR));
            }
        }
        return movimentos;
    }
    private boolean podeRoque(Peca torre) { return torre instanceof Torre && torre.getCor() == getCor() && !torre.jaMoveu(); }
    @Override
    public String getSimbolo() { return getCor() == Cor.BRANCA ? "♔" : "♚"; }
}

class Tabuleiro {
    private static final int[][] DIRECOES_RETAS     = { {-1, 0}, {1, 0}, {0, -1}, {0, 1} };
    private static final int[][] DIRECOES_DIAGONAIS = { {-1, -1}, {-1, 1}, {1, -1}, {1, 1} };
    private final Peca[][] grade = new Peca[8][8];
    private Posicao alvoEnPassant; 

    public Tabuleiro() { montarPosicaoInicial(); }

    private void montarPosicaoInicial() {
        for (int coluna = 0; coluna < 8; coluna++) {
            grade[1][coluna] = new Peao(Cor.PRETA);
            grade[6][coluna] = new Peao(Cor.BRANCA);
        }
        grade[0][0] = new Torre(Cor.PRETA);   grade[0][7] = new Torre(Cor.PRETA);
        grade[0][1] = new Cavalo(Cor.PRETA);  grade[0][6] = new Cavalo(Cor.PRETA);
        grade[0][2] = new Bispo(Cor.PRETA);   grade[0][5] = new Bispo(Cor.PRETA);
        grade[0][3] = new Rainha(Cor.PRETA);  grade[0][4] = new Rei(Cor.PRETA);
        grade[7][0] = new Torre(Cor.BRANCA);  grade[7][7] = new Torre(Cor.BRANCA);
        grade[7][1] = new Cavalo(Cor.BRANCA); grade[7][6] = new Cavalo(Cor.BRANCA);
        grade[7][2] = new Bispo(Cor.BRANCA);  grade[7][5] = new Bispo(Cor.BRANCA);
        grade[7][3] = new Rainha(Cor.BRANCA); grade[7][4] = new Rei(Cor.BRANCA);
    }

    public Peca pecaEm(Posicao posicao) {
        if (posicao == null || !posicao.isValida()) return null;
        return grade[posicao.getLinha()][posicao.getColuna()];
    }

    public Posicao getAlvoEnPassant() { return alvoEnPassant; }
    public Posicao posicaoDoRei(Cor cor) {
        for (int linha = 0; linha < 8; linha++)
            for (int coluna = 0; coluna < 8; coluna++)
                if (grade[linha][coluna] instanceof Rei && grade[linha][coluna].getCor() == cor)
                    return new Posicao(linha, coluna);
        return null;
    }

    public boolean casaAtacada(Posicao alvo, Cor atacante) {
        int linhaPeao = atacante == Cor.BRANCA ? alvo.getLinha() + 1 : alvo.getLinha() - 1;
        for (int dc : new int[] {-1, 1}) {
            Peca peca = pecaEm(new Posicao(linhaPeao, alvo.getColuna() + dc));
            if (peca instanceof Peao && peca.getCor() == atacante) return true;
        }
        for (int[] d : Cavalo.DESLOCAMENTOS) {
            Peca peca = pecaEm(alvo.deslocar(d[0], d[1]));
            if (peca instanceof Cavalo && peca.getCor() == atacante) return true;
        }
        for (int[][] direcoes : new int[][][] { DIRECOES_RETAS, DIRECOES_DIAGONAIS })
            for (int[] d : direcoes) {
                Peca peca = pecaEm(alvo.deslocar(d[0], d[1]));
                if (peca instanceof Rei && peca.getCor() == atacante) return true;
            }
        for (int[][] direcoes : new int[][][] { DIRECOES_RETAS, DIRECOES_DIAGONAIS })
            for (int[] d : direcoes) {
                Posicao atual = alvo.deslocar(d[0], d[1]);
                while (atual.isValida()) {
                    Peca peca = pecaEm(atual);
                    if (peca != null) {
                        if (peca.getCor() == atacante && (peca instanceof Rainha || (peca instanceof Torre && ehReta(d)) || (peca instanceof Bispo && !ehReta(d)))) {
                            return true;
                        }
                        break; 
                    }
                    atual = atual.deslocar(d[0], d[1]);
                }
            }
        return false;
    }

    private boolean ehReta(int[] d) { return d[0] == 0 || d[1] == 0; }

    public void executarMovimento(Movimento m) {
        Posicao origem = m.getOrigem();
        Posicao destino = m.getDestino();
        Peca peca = grade[origem.getLinha()][origem.getColuna()];

        m.setPecaMovida(peca);
        m.setPecaJaMoveuAntes(peca.jaMoveu());
        m.setAlvoEnPassantAnterior(alvoEnPassant);
        m.setPecaCapturada(null);
        m.setPosicaoCapturada(null);
        alvoEnPassant = null; 

        switch (m.getTipo()) {
            case ROQUE_MENOR:
            case ROQUE_MAIOR: {
                boolean menor = m.getTipo() == Movimento.Tipo.ROQUE_MENOR;
                Posicao torreOrigem  = new Posicao(origem.getLinha(), menor ? 7 : 0);
                Posicao torreDestino = new Posicao(origem.getLinha(), menor ? 5 : 3);
                Peca torre = grade[torreOrigem.getLinha()][torreOrigem.getColuna()];

                m.setTorreMovida(torre);
                m.setTorreJaMoveuAntes(torre.jaMoveu());

                grade[destino.getLinha()][destino.getColuna()] = peca;
                grade[origem.getLinha()][origem.getColuna()] = null;
                grade[torreDestino.getLinha()][torreDestino.getColuna()] = torre;
                grade[torreOrigem.getLinha()][torreOrigem.getColuna()] = null;
                torre.setJaMoveu(true);
                break;
            }
            case EN_PASSANT: {
                int direcao = peca.getCor() == Cor.BRANCA ? -1 : 1;
                Posicao posPeaoCapturado = destino.deslocar(-direcao, 0);
                m.setPecaCapturada(grade[posPeaoCapturado.getLinha()][posPeaoCapturado.getColuna()]);
                m.setPosicaoCapturada(posPeaoCapturado);

                grade[posPeaoCapturado.getLinha()][posPeaoCapturado.getColuna()] = null;
                grade[destino.getLinha()][destino.getColuna()] = peca;
                grade[origem.getLinha()][origem.getColuna()] = null;
                break;
            }
            default: { 
                Peca capturada = grade[destino.getLinha()][destino.getColuna()];
                if (capturada != null) {
                    m.setPecaCapturada(capturada);
                    m.setPosicaoCapturada(destino);
                }
                Peca pecaFinal = m.getTipo() == Movimento.Tipo.PROMOCAO ? m.getPecaPromocao() : peca;
                grade[destino.getLinha()][destino.getColuna()] = pecaFinal;
                grade[origem.getLinha()][origem.getColuna()] = null;
                break;
            }
        }
        peca.setJaMoveu(true);
        if (peca instanceof Peao && Math.abs(destino.getLinha() - origem.getLinha()) == 2) {
            int linhaMedia = (origem.getLinha() + destino.getLinha()) / 2;
            alvoEnPassant = new Posicao(linhaMedia, origem.getColuna());
        }
    }

    public void desfazerMovimento(Movimento m) {
        Posicao origem = m.getOrigem();
        Posicao destino = m.getDestino();
        Peca peca = m.getPecaMovida();

        alvoEnPassant = m.getAlvoEnPassantAnterior();

        switch (m.getTipo()) {
            case ROQUE_MENOR:
            case ROQUE_MAIOR: {
                boolean menor = m.getTipo() == Movimento.Tipo.ROQUE_MENOR;
                Posicao torreOrigem  = new Posicao(origem.getLinha(), menor ? 7 : 0);
                Posicao torreDestino = new Posicao(origem.getLinha(), menor ? 5 : 3);
                Peca torre = m.getTorreMovida();

                grade[origem.getLinha()][origem.getColuna()] = peca;
                grade[destino.getLinha()][destino.getColuna()] = null;
                grade[torreOrigem.getLinha()][torreOrigem.getColuna()] = torre;
                grade[torreDestino.getLinha()][torreDestino.getColuna()] = null;
                torre.setJaMoveu(m.isTorreJaMoveuAntes());
                break;
            }
            case EN_PASSANT: {
                Posicao posPeao = m.getPosicaoCapturada();
                grade[origem.getLinha()][origem.getColuna()] = peca;
                grade[destino.getLinha()][destino.getColuna()] = null;
                grade[posPeao.getLinha()][posPeao.getColuna()] = m.getPecaCapturada();
                break;
            }
            default: { 
                grade[origem.getLinha()][origem.getColuna()] = peca;
                grade[destino.getLinha()][destino.getColuna()] = m.getPecaCapturada();
                break;
            }
        }
        peca.setJaMoveu(m.isPecaJaMoveuAntes());
    }
}

class Jogo {
    public enum Estado { EM_ANDAMENTO, XEQUE, XEQUE_MATE, EMPATE }

    private final Tabuleiro tabuleiro;
    private final List<Movimento> historico;
    private Cor turno;
    private Estado estado;

    public Jogo() {
        this.tabuleiro = new Tabuleiro();
        this.historico = new ArrayList<>();
        this.turno = Cor.BRANCA;
        this.estado = Estado.EM_ANDAMENTO;
    }

    public Tabuleiro getTabuleiro() { return tabuleiro; }
    public Cor getTurno()           { return turno; }
    public Estado getEstado()       { return estado; }
    public boolean acabou() { return estado == Estado.XEQUE_MATE || estado == Estado.EMPATE; }
    public boolean podeDesfazer() { return !historico.isEmpty(); }
    public Movimento getUltimoMovimento() { return historico.isEmpty() ? null : historico.get(historico.size() - 1); }

    public boolean estaEmXeque(Cor cor) {
        Posicao rei = tabuleiro.posicaoDoRei(cor);
        return rei != null && tabuleiro.casaAtacada(rei, cor.oposta());
    }

    public List<Movimento> movimentosLegais(Posicao origem) {
        List<Movimento> legais = new ArrayList<>();
        Peca peca = tabuleiro.pecaEm(origem);
        if (peca == null || peca.getCor() != turno) return legais;

        for (Movimento movimento : peca.movimentosPseudoLegais(tabuleiro, origem)) {
            if (!deixaReiEmXeque(movimento, peca.getCor())) legais.add(movimento);
        }
        return legais;
    }

    public void executarMovimento(Movimento movimento) {
        tabuleiro.executarMovimento(movimento);
        historico.add(movimento);
        turno = turno.oposta();
        atualizarEstado();
    }

    public void desfazerUltimoMovimento() {
        if (historico.isEmpty()) return;
        Movimento ultimo = historico.remove(historico.size() - 1);
        tabuleiro.desfazerMovimento(ultimo);
        turno = turno.oposta();
        atualizarEstado();
    }

    public List<Peca> pecasCapturadas(Cor cor) {
        List<Peca> capturadas = new ArrayList<>();
        for (Movimento movimento : historico) {
            Peca capturada = movimento.getPecaCapturada();
            if (capturada != null && capturada.getCor() == cor) capturadas.add(capturada);
        }
        return capturadas;
    }

    private boolean deixaReiEmXeque(Movimento movimento, Cor corQueMove) {
        tabuleiro.executarMovimento(movimento);
        boolean emXeque = estaEmXeque(corQueMove);
        tabuleiro.desfazerMovimento(movimento);
        return emXeque;
    }

    private boolean existeAlgumLanceLegal(Cor cor) {
        for (int linha = 0; linha < 8; linha++) {
            for (int coluna = 0; coluna < 8; coluna++) {
                Peca peca = tabuleiro.pecaEm(new Posicao(linha, coluna));
                if (peca == null || peca.getCor() != cor) continue;
                Posicao origem = new Posicao(linha, coluna);
                for (Movimento movimento : peca.movimentosPseudoLegais(tabuleiro, origem)) {
                    if (!deixaReiEmXeque(movimento, peca.getCor())) return true;
                }
            }
        }
        return false;
    }

    private void atualizarEstado() {
        boolean emXeque = estaEmXeque(turno);
        boolean temLance = existeAlgumLanceLegal(turno);
        if (emXeque && !temLance)       estado = Estado.XEQUE_MATE;
        else if (!emXeque && !temLance) estado = Estado.EMPATE;
        else if (emXeque)               estado = Estado.XEQUE;
        else                            estado = Estado.EM_ANDAMENTO;
    }
}

public class Xadrez extends JFrame {
    private static final Color CASA_CLARA  = new Color(240, 217, 181);
    private static final Color CASA_ESCURA = new Color(181, 136, 99);
    private static final Color DESTAQUE_SELECAO     = new Color(249, 238, 82);
    private static final Color DESTAQUE_MOVIMENTO   = new Color(123, 181, 92);
    private static final Color DESTAQUE_ULTIMO_LANCE = new Color(244, 201, 111);
    private static final Color DESTAQUE_XEQUE       = new Color(209, 89, 71);

    private final Usuario usuario;
    private final CardLayout cardLayout;
    private final JPanel painelPrincipal;
    private JPanel painelJogo;

    private final JButton[][] casas = new JButton[8][8];
    private final JLabel labelStatus = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel labelCapturasBrancas = new JLabel(" ");
    private final JLabel labelCapturasPretas = new JLabel(" ");
    
    private Jogo jogo;
    private Posicao selecao; 

    private JComboBox<String> cbModo;
    private JComboBox<String> cbDificuldade;
    private JTextArea txtConquistas;
    private JTextArea txtHistorico;
    private boolean isSinglePlayer = true;

    private final String[] TODAS_CONQUISTAS = {
        "♟️ Primeiro Passo (Jogar uma partida de xadrez)",
        "👑 Xeque-Mate! (Vencer uma partida)",
        "🧠 Mestre Estrategista (Vencer da CPU no modo Difícil)"
    };

    public Xadrez(Usuario usuario) {
        super("Xadrez");
        this.usuario = usuario;
        this.jogo = new Jogo();
        
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setIconImage(new ImageIcon("icon.png").getImage());

        cardLayout = new CardLayout();
        painelPrincipal = new JPanel(cardLayout);

        painelPrincipal.add(criarPainelMenu(), "MENU");
        painelPrincipal.add(criarPainelJogo(), "JOGO");

        add(painelPrincipal);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel criarPainelMenu() {
        JPanel menuPrincipal = new JPanel(new BorderLayout(20, 0)); 
        menuPrincipal.setPreferredSize(new Dimension(650, 320));
        menuPrincipal.setBackground(Color.BLACK);
        menuPrincipal.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel painelControles = new JPanel(new GridLayout(6, 1, 5, 10));
        painelControles.setPreferredSize(new Dimension(280, 240));
        painelControles.setOpaque(false);

        JLabel lblTitulo = new JLabel("XADREZ", SwingConstants.CENTER);
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        painelControles.add(lblTitulo);
        
        JPanel painelModo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        painelModo.setOpaque(false);
        painelModo.add(new JLabel("<html><font color='white'>Modo: </font></html>"));
        cbModo = new JComboBox<>(new String[]{"1 Jogador (vs CPU)", "2 Jogadores (Local)"});
        painelModo.add(cbModo);
        painelControles.add(painelModo);

        JPanel painelDificuldade = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        painelDificuldade.setOpaque(false);
        painelDificuldade.add(new JLabel("<html><font color='white'>Dificuldade CPU: </font></html>"));
        cbDificuldade = new JComboBox<>(new String[]{"Fácil", "Médio", "Difícil"});
        cbDificuldade.setSelectedIndex(1);
        painelDificuldade.add(cbDificuldade);
        painelControles.add(painelDificuldade);

        JButton btnJogar = new JButton("▶️ Jogar");
        btnJogar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnJogar.addActionListener(e -> prepararJogo());
        painelControles.add(btnJogar);

        JButton btnVoltar = new JButton("🔙 Voltar ao Lobby");
        btnVoltar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVoltar.addActionListener(e -> {
            dispose();
            new MenuJogos(usuario).setVisible(true);
        });
        painelControles.add(btnVoltar);

        JTabbedPane abasLadoDireito = new JTabbedPane();
        abasLadoDireito.setFocusable(false);

        JPanel painelRegras = new JPanel(new BorderLayout());
        painelRegras.setOpaque(false);
        JTextArea txtRegras = new JTextArea();
        txtRegras.setEditable(false);
        txtRegras.setBackground(new Color(20, 20, 20));
        txtRegras.setForeground(Color.WHITE);
        txtRegras.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txtRegras.setText("\n  REGRAS BÁSICAS:\n  O objetivo é dar Xeque-Mate no rei \n  adversário.\n\n  MODOS:\n  Fácil: A CPU joga aleatoriamente.\n  Médio: A CPU busca ganhar material.\n  Difícil: A CPU analisa o futuro.");
        painelRegras.add(new JScrollPane(txtRegras), BorderLayout.CENTER);

        JPanel painelConquistas = new JPanel(new BorderLayout());
        painelConquistas.setOpaque(false);
        txtConquistas = new JTextArea();
        txtConquistas.setEditable(false);
        txtConquistas.setBackground(new Color(20, 20, 20));
        txtConquistas.setForeground(Color.CYAN);
        txtConquistas.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtConquistas.setMargin(new Insets(5, 5, 5, 5));
        carregarConquistas();
        painelConquistas.add(new JScrollPane(txtConquistas), BorderLayout.CENTER);
        
        JPanel painelHistorico = new JPanel(new BorderLayout());
        painelHistorico.setOpaque(false);
        txtHistorico = new JTextArea();
        txtHistorico.setEditable(false);
        txtHistorico.setBackground(new Color(20, 20, 20));
        txtHistorico.setForeground(Color.LIGHT_GRAY);
        txtHistorico.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtHistorico.setMargin(new Insets(5, 5, 5, 5));
        carregarHistorico();
        painelHistorico.add(new JScrollPane(txtHistorico), BorderLayout.CENTER);

        abasLadoDireito.addTab("📖 Regras", painelRegras);
        abasLadoDireito.addTab("⭐ Conquistas", painelConquistas);
        abasLadoDireito.addTab("📜 Histórico", painelHistorico);

        menuPrincipal.add(painelControles, BorderLayout.WEST);
        menuPrincipal.add(abasLadoDireito, BorderLayout.CENTER);

        return menuPrincipal;
    }

    private void carregarConquistas() {
        StringBuilder sb = new StringBuilder();
        List<String> list = usuario.getConquistas();
        sb.append("Status das suas conquistas:\n\n");
        for (String c : TODAS_CONQUISTAS) {
            if (list.contains(c)) sb.append("🔓 ").append(c).append("\n");
            else sb.append("🔒 ").append(c).append("\n");
        }
        txtConquistas.setText(sb.toString());
    }
    
    private void carregarHistorico() {
        if(txtHistorico == null) return;
        StringBuilder sb = new StringBuilder();
        List<Partida> hist = usuario.getHistoricoPartidas();
        sb.append("Suas últimas partidas jogadas:\n\n");
        if(hist.isEmpty()) {
            sb.append(" Nenhuma partida registrada.");
        } else {
            for(Partida p : hist) {
                if(p.getJogo().equals("Xadrez"))
                    sb.append(String.format(" [%s] %s\n", p.getData(), p.getResultado()));
            }
        }
        txtHistorico.setText(sb.toString());
        txtHistorico.setCaretPosition(0);
    }

    private JPanel criarPainelJogo() {
        painelJogo = new JPanel(new BorderLayout());
        painelJogo.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "voltarMenu");
        painelJogo.getActionMap().put("voltarMenu", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evento) {
                cardLayout.show(painelPrincipal, "MENU");
                painelPrincipal.setPreferredSize(new Dimension(650, 320));
                pack();
                setLocationRelativeTo(null);
            }
        });
        labelStatus.setFont(labelStatus.getFont().deriveFont(Font.BOLD, 18f));
        labelStatus.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        painelJogo.add(labelStatus, BorderLayout.NORTH);

        JPanel painelTabuleiro = new JPanel(new GridLayout(8, 8, 2, 2));
        painelTabuleiro.setPreferredSize(new Dimension(560, 560));
        painelTabuleiro.setBackground(Color.DARK_GRAY);
        for (int linha = 0; linha < 8; linha++) {
            for (int coluna = 0; coluna < 8; coluna++) {
                Posicao posicao = new Posicao(linha, coluna);
                JButton casa = new JButton();
    
                casa.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 40));
                casa.setFocusPainted(false);
                casa.setBorderPainted(false);
                casa.addActionListener(evento -> aoClicar(posicao));
                casas[linha][coluna] = casa;
                painelTabuleiro.add(casa);
            }
        }
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(painelTabuleiro);
        painelJogo.add(centro, BorderLayout.CENTER);

        JPanel painelSul = new JPanel(new BorderLayout(8, 8));
        painelSul.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));

        JPanel painelCapturas = new JPanel(new GridLayout(2, 1, 4, 4));
        labelCapturasBrancas.setFont(labelCapturasBrancas.getFont().deriveFont(Font.PLAIN, 18f));
        labelCapturasPretas.setFont(labelCapturasPretas.getFont().deriveFont(Font.PLAIN, 18f));
        painelCapturas.add(labelCapturasBrancas);
        painelCapturas.add(labelCapturasPretas);
        painelSul.add(painelCapturas, BorderLayout.CENTER);

        JPanel painelBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton botaoNovo = new JButton("Desistir / Menu");
        botaoNovo.addActionListener(evento -> {
            cardLayout.show(painelPrincipal, "MENU");
            painelPrincipal.setPreferredSize(new Dimension(650, 320));
            pack();
            setLocationRelativeTo(null);
        });
        JButton botaoDesfazer = new JButton("Desfazer lance");
        botaoDesfazer.addActionListener(evento -> desfazer());
        painelBotoes.add(botaoDesfazer);
        painelBotoes.add(botaoNovo);
        painelSul.add(painelBotoes, BorderLayout.SOUTH);

        painelJogo.add(painelSul, BorderLayout.SOUTH);
        return painelJogo;
    }

    private void prepararJogo() {
        painelPrincipal.setPreferredSize(new Dimension(600, 750));
        pack();
        setLocationRelativeTo(null);

        isSinglePlayer = cbModo.getSelectedIndex() == 0;
        jogo = new Jogo();
        selecao = null;

        if (!usuario.getConquistas().contains(TODAS_CONQUISTAS[0])) {
            usuario.adicionarConquista(TODAS_CONQUISTAS[0]);
            BancoDeDados.salvarUsuario(usuario);
        }

        atualizarInterface();
        cardLayout.show(painelPrincipal, "JOGO");
    }

    private void aoClicar(Posicao posicao) {
        if (jogo.acabou()) return;
        if (isSinglePlayer && jogo.getTurno() == Cor.PRETA) return; 

        if (selecao != null && selecao.equals(posicao)) {
            selecao = null; 
        } else if (selecao != null) {
            List<Movimento> opcoes = lancesPara(posicao);
            if (!opcoes.isEmpty()) {
                Movimento escolhido = opcoes.size() == 1 ? opcoes.get(0) : perguntarPromocao(opcoes);
                jogo.executarMovimento(escolhido);
                selecao = null;
                atualizarInterface();
                if (jogo.acabou()) anunciarFimDeJogo();
                else verificarCPU();
                return;
            } else {
                tentarSelecionar(posicao); 
            }
        } else {
            tentarSelecionar(posicao);
        }
        atualizarInterface();
    }

    private void verificarCPU() {
        if (!jogo.acabou() && isSinglePlayer && jogo.getTurno() == Cor.PRETA) {
            fazerJogadaCPU();
        }
    }

    private void fazerJogadaCPU() {
        labelStatus.setText("CPU Pensando...");
        SwingWorker<Movimento, Void> worker = new SwingWorker<>() {
            @Override
            protected Movimento doInBackground() {
                List<Movimento> moves = getAllLegalMoves(Cor.PRETA);
                if (moves.isEmpty()) return null;
                
                String dif = (String) cbDificuldade.getSelectedItem();
                if (dif.equals("Fácil")) {
                    return moves.get(new Random().nextInt(moves.size()));
                } else if (dif.equals("Médio")) {
                    return getMelhorMovimento(moves, 1);
                } else {
                    return getMelhorMovimento(moves, 2); 
                }
            }

            @Override
            protected void done() {
                try {
                    Movimento m = get();
                    if (m != null && !jogo.acabou()) {
                        jogo.executarMovimento(m);
                        atualizarInterface();
                        if (jogo.acabou()) anunciarFimDeJogo();
                    }
                } catch (Exception ex) {}
            }
        };
        worker.execute();
    }

    private Movimento getMelhorMovimento(List<Movimento> moves, int depth) {
        List<Movimento> melhores = new ArrayList<>();
        int melhorScore = Integer.MIN_VALUE;
        for (Movimento m : moves) {
            jogo.executarMovimento(m);
            int score = minimax(depth - 1, Integer.MIN_VALUE, Integer.MAX_VALUE, false);
            jogo.desfazerUltimoMovimento();
            
            if (score > melhorScore) {
                melhorScore = score;
                melhores.clear();
                melhores.add(m);
            } else if (score == melhorScore) {
                melhores.add(m);
            }
        }
        return melhores.get(new Random().nextInt(melhores.size()));
    }

    private int minimax(int depth, int alpha, int beta, boolean maximizando) {
        if (depth == 0 || jogo.acabou()) return avaliarTabuleiro();
        
        List<Movimento> moves = getAllLegalMoves(jogo.getTurno());
        if (maximizando) {
            int maxEval = Integer.MIN_VALUE;
            for (Movimento m : moves) {
                jogo.executarMovimento(m);
                int eval = minimax(depth - 1, alpha, beta, false);
                jogo.desfazerUltimoMovimento();
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Movimento m : moves) {
                jogo.executarMovimento(m);
                int eval = minimax(depth - 1, alpha, beta, true);
                jogo.desfazerUltimoMovimento();
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) break;
            }
            return minEval;
        }
    }

    private int avaliarTabuleiro() {
        int score = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Peca p = jogo.getTabuleiro().pecaEm(new Posicao(r, c));
                if (p != null) {
                    int valor = p instanceof Rainha ? 90 : p instanceof Torre ? 50 : p instanceof Bispo ? 30 : p instanceof Cavalo ? 30 : p instanceof Peao ? 10 : 900;
                    if (p.getCor() == Cor.PRETA) score += valor;
                    else score -= valor;
                }
            }
        }
        return score;
    }

    private List<Movimento> getAllLegalMoves(Cor cor) {
        List<Movimento> moves = new ArrayList<>();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Posicao p = new Posicao(r, c);
                Peca peca = jogo.getTabuleiro().pecaEm(p);
                if (peca != null && peca.getCor() == cor) {
                    moves.addAll(jogo.movimentosLegais(p));
                }
            }
        }
        return moves;
    }

    private void tentarSelecionar(Posicao posicao) {
        Peca peca = jogo.getTabuleiro().pecaEm(posicao);
        selecao = (peca != null && peca.getCor() == jogo.getTurno()) ? posicao : null;
    }

    private List<Movimento> lancesPara(Posicao destino) {
        List<Movimento> opcoes = new ArrayList<>();
        if (selecao == null) return opcoes;
        for (Movimento movimento : jogo.movimentosLegais(selecao)) {
            if (movimento.getDestino().equals(destino)) opcoes.add(movimento);
        }
        return opcoes;
    }

    private Movimento perguntarPromocao(List<Movimento> opcoes) {
        String[] nomes = {"Rainha", "Torre", "Bispo", "Cavalo"};
        int escolha = JOptionPane.showOptionDialog(this,
                "O peão chegou à última casa. Escolha a peça da promoção:",
                "Promoção", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, nomes, nomes[0]);
        String nome = escolha >= 0 ? nomes[escolha] : "Rainha";
        for (Movimento movimento : opcoes) {
            if (movimento.getPecaPromocao().getClass().getSimpleName().equals(nome)) return movimento;
        }
        return opcoes.get(0);
    }

    private void anunciarFimDeJogo() {
        String resultadoTexto;
        if (jogo.getEstado() == Jogo.Estado.XEQUE_MATE) {
            String vencedor = jogo.getTurno() == Cor.BRANCA ? "Pretas" : "Brancas";
            resultadoTexto = "Vitória das " + vencedor;
            JOptionPane.showMessageDialog(this, "Xeque-mate! As " + vencedor + " venceram.", "Fim de jogo", JOptionPane.INFORMATION_MESSAGE);

            boolean salvou = false;
            if (!usuario.getConquistas().contains(TODAS_CONQUISTAS[1])) {
                usuario.adicionarConquista(TODAS_CONQUISTAS[1]);
                salvou = true;
            }
            if (isSinglePlayer && vencedor.equals("Brancas") && cbDificuldade.getSelectedItem().equals("Difícil")) {
                if (!usuario.getConquistas().contains(TODAS_CONQUISTAS[2])) {
                    usuario.adicionarConquista(TODAS_CONQUISTAS[2]);
                    salvou = true;
                }
            }
            if (salvou) BancoDeDados.salvarUsuario(usuario);

        } else {
            resultadoTexto = "Empate";
            JOptionPane.showMessageDialog(this, "Empate por afogamento: o rei não tem lances legais, mas não está em xeque.", "Fim de jogo", JOptionPane.INFORMATION_MESSAGE);
        }

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String modo = isSinglePlayer ? "vs CPU (" + cbDificuldade.getSelectedItem() + ")" : "Local";
        Partida partida = new Partida("Xadrez", resultadoTexto + " - " + modo, dtf.format(LocalDateTime.now()));
        usuario.adicionarPartida(partida);
        BancoDeDados.salvarUsuario(usuario);

        painelPrincipal.setPreferredSize(new Dimension(650, 320));
        pack();
        setLocationRelativeTo(null);
        cardLayout.show(painelPrincipal, "MENU");
        carregarConquistas();
        carregarHistorico();
    }

    private void desfazer() {
        if (!jogo.podeDesfazer()) return;
        jogo.desfazerUltimoMovimento();
        if (isSinglePlayer && jogo.getTurno() == Cor.PRETA && jogo.podeDesfazer()) {
            jogo.desfazerUltimoMovimento();
        }
        selecao = null;
        atualizarInterface();
    }

    private void atualizarInterface() {
        Tabuleiro tabuleiro = jogo.getTabuleiro();
        Movimento ultimoLance = jogo.getUltimoMovimento();

        Posicao reiEmXeque = null;
        if (jogo.getEstado() == Jogo.Estado.XEQUE || jogo.getEstado() == Jogo.Estado.XEQUE_MATE) {
            reiEmXeque = tabuleiro.posicaoDoRei(jogo.getTurno());
        }

        List<Movimento> lancesDaSelecao = new ArrayList<>();
        if (selecao != null) lancesDaSelecao.addAll(jogo.movimentosLegais(selecao));

        for (int linha = 0; linha < 8; linha++) {
            for (int coluna = 0; coluna < 8; coluna++) {
                Posicao posicao = new Posicao(linha, coluna);
                Peca peca = tabuleiro.pecaEm(posicao);
                JButton casa = casas[linha][coluna];

                casa.setText(peca == null ? "" : peca.getSimbolo());
                casa.setForeground(peca != null && peca.getCor() == Cor.BRANCA ? new Color(50, 50, 50) : Color.BLACK);
                casa.setBackground(corDaCasa(posicao, linha, coluna, ultimoLance, reiEmXeque, lancesDaSelecao));
            }
        }

        labelStatus.setText(textoDeStatus());
        labelCapturasBrancas.setText("Brancas capturaram: " + simbolosCapturados(Cor.PRETA));
        labelCapturasPretas.setText("Pretas capturaram: " + simbolosCapturados(Cor.BRANCA));
    }

    private Color corDaCasa(Posicao posicao, int linha, int coluna, Movimento ultimoLance, Posicao reiEmXeque, List<Movimento> lancesDaSelecao) {
        Color cor = (linha + coluna) % 2 == 0 ? CASA_CLARA : CASA_ESCURA;
        if (ultimoLance != null && (posicao.equals(ultimoLance.getOrigem()) || posicao.equals(ultimoLance.getDestino()))) {
            cor = DESTAQUE_ULTIMO_LANCE;
        }
        if (posicao.equals(reiEmXeque)) cor = DESTAQUE_XEQUE;
        if (posicao.equals(selecao))    cor = DESTAQUE_SELECAO;
        for (Movimento lance : lancesDaSelecao) {
            if (lance.getDestino().equals(posicao)) { cor = DESTAQUE_MOVIMENTO; break; }
        }
        return cor;
    }

    private String textoDeStatus() {
        String vez = jogo.getTurno() == Cor.BRANCA ? "Brancas" : "Pretas";
        switch (jogo.getEstado()) {
            case XEQUE_MATE: return "Xeque-mate! Vitória das " + (jogo.getTurno() == Cor.BRANCA ? "Pretas" : "Brancas");
            case EMPATE:     return "Empate por afogamento";
            case XEQUE:      return "Xeque! Vez das " + vez;
            default:         return "Vez das " + vez;
        }
    }

    private String simbolosCapturados(Cor cor) {
        StringBuilder simbolos = new StringBuilder();
        for (Peca peca : jogo.pecasCapturadas(cor)) simbolos.append(peca.getSimbolo()).append(' ');
        return simbolos.length() == 0 ? "—" : simbolos.toString();
    }
}
