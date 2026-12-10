import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gera um relatório de cobertura em português, mais fácil de ler que o HTML padrão do JaCoCo, a partir do
 * jacoco.xml. Roda sozinho no {@code mvn verify} (exec-maven-plugin, logo depois do jacoco:report) e não entra
 * no jar: é um programa de um arquivo só, executado com {@code java RelatorioCobertura.java}.
 *
 * <p>Argumentos: jacoco.xml de entrada, index.html de saída, cobertura mínima de branches das services (0 a 1)
 * e o padrão de pacote que conta para a meta (o mesmo do jacoco:check).</p>
 */
public class RelatorioCobertura {

    record Contador(long perdidos, long cobertos) {
        long total() { return perdidos + cobertos; }
        double razao() { return total() == 0 ? 1 : (double) cobertos / total(); }
        Contador mais(Contador o) { return new Contador(perdidos + o.perdidos, cobertos + o.cobertos); }
        static final Contador VAZIO = new Contador(0, 0);
    }

    record Metodo(String nome, int linha, Contador linhas, Contador branches) {}

    record Linha(int numero, int branchesPerdidos, int branchesCobertos, boolean semTeste) {}

    record Arquivo(String pacote, String nome, Map<String, Contador> contadores, List<Metodo> metodos, List<Linha> problemas) {}

    record Pacote(String nome, Map<String, Contador> contadores, List<Arquivo> arquivos) {}

    // Nome legível de cada pacote e o que ele guarda.
    static final Map<String, String[]> CAMADAS = new LinkedHashMap<>();
    static {
        CAMADAS.put("kl/club/service/Service", new String[]{"Service", "Regras de negócio. É a camada que conta para a meta."});
        CAMADAS.put("kl/club/service/Controller", new String[]{"Controller", "Rotas REST; só repassam para as services."});
        CAMADAS.put("kl/club/service/Exception", new String[]{"Exception", "Exceções de negócio e o tratador global de erros."});
        CAMADAS.put("kl/club/service/Model/Mapper", new String[]{"Mapper", "Conversão entre DTO e entidade."});
        CAMADAS.put("kl/club/service/Model/Entity", new String[]{"Entity", "Entidades JPA."});
        CAMADAS.put("kl/club/service/Model/enums", new String[]{"Enums", "Status, formas de pagamento e afins."});
        CAMADAS.put("kl/club/service/Model/DTO", new String[]{"DTO", "Records de entrada e saída da API."});
        CAMADAS.put("kl/club/service/Repository", new String[]{"Repository", "Consultas do Spring Data (interfaces)."});
        CAMADAS.put("kl/club/service/Config", new String[]{"Config", "CORS e documentação do Swagger."});
        CAMADAS.put("kl/club/service", new String[]{"Aplicação", "Classe que sobe o Spring Boot."});
    }

    public static void main(String[] args) throws Exception {
        Path entrada = Path.of(args.length > 0 ? args[0] : "target/site/jacoco/jacoco.xml");
        Path saida = Path.of(args.length > 1 ? args[1] : "target/site/cobertura/index.html");
        double minimo = args.length > 2 ? Double.parseDouble(args[2]) : 0.5;
        String pacoteMeta = args.length > 3 ? args[3].replaceAll("/\\*+$", "") : "kl/club/service/Service";

        if (!Files.exists(entrada)) {
            System.out.println("[cobertura] " + entrada + " nao existe (testes pulados?). Relatorio nao gerado.");
            return;
        }
        List<Pacote> pacotes = ler(entrada);
        Files.createDirectories(saida.getParent());
        Files.writeString(saida, html(pacotes, minimo, pacoteMeta), StandardCharsets.UTF_8);
        System.out.println("[cobertura] Relatorio gerado em " + saida.toAbsolutePath());
    }

    // ---------------------------------------------------------------- leitura do jacoco.xml

    static List<Pacote> ler(Path xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        f.setNamespaceAware(false);
        Document doc = f.newDocumentBuilder().parse(xml.toFile());
        List<Pacote> pacotes = new ArrayList<>();
        for (Element p : filhos(doc.getDocumentElement(), "package")) {
            String nomePacote = p.getAttribute("name");
            Map<String, List<Metodo>> metodosPorArquivo = new LinkedHashMap<>();
            for (Element c : filhos(p, "class")) {
                String arquivo = c.getAttribute("sourcefilename");
                for (Element m : filhos(c, "method")) {
                    String nome = m.getAttribute("name");
                    if (nome.startsWith("lambda$") || nome.equals("<clinit>")) continue;
                    if (nome.equals("<init>")) nome = "construtor";
                    String classe = c.getAttribute("name");
                    if (classe.contains("$")) nome = classe.substring(classe.indexOf('$') + 1) + "." + nome;
                    Map<String, Contador> cm = contadores(m);
                    metodosPorArquivo.computeIfAbsent(arquivo, k -> new ArrayList<>())
                            .add(new Metodo(nome, inteiro(m.getAttribute("line")), cm.getOrDefault("LINE", Contador.VAZIO), cm.getOrDefault("BRANCH", Contador.VAZIO)));
                }
            }
            List<Arquivo> arquivos = new ArrayList<>();
            for (Element s : filhos(p, "sourcefile")) {
                List<Linha> problemas = new ArrayList<>();
                for (Element l : filhos(s, "line")) {
                    int mi = inteiro(l.getAttribute("mi")), ci = inteiro(l.getAttribute("ci"));
                    int mb = inteiro(l.getAttribute("mb")), cb = inteiro(l.getAttribute("cb"));
                    boolean semTeste = ci == 0 && mi > 0;
                    if (semTeste || mb > 0) problemas.add(new Linha(inteiro(l.getAttribute("nr")), mb, cb, semTeste));
                }
                String nome = s.getAttribute("name");
                arquivos.add(new Arquivo(nomePacote, nome, contadores(s), metodosPorArquivo.getOrDefault(nome, List.of()), problemas));
            }
            pacotes.add(new Pacote(nomePacote, contadores(p), arquivos));
        }
        return pacotes;
    }

    static List<Element> filhos(Element pai, String tag) {
        List<Element> r = new ArrayList<>();
        NodeList nl = pai.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            if (n instanceof Element e && e.getTagName().equals(tag)) r.add(e);
        }
        return r;
    }

    static Map<String, Contador> contadores(Element e) {
        Map<String, Contador> m = new LinkedHashMap<>();
        for (Element c : filhos(e, "counter")) {
            m.put(c.getAttribute("type"), new Contador(inteiro(c.getAttribute("missed")), inteiro(c.getAttribute("covered"))));
        }
        return m;
    }

    static int inteiro(String s) {
        return s == null || s.isEmpty() ? 0 : Integer.parseInt(s);
    }

    // ---------------------------------------------------------------- HTML

    static String html(List<Pacote> pacotes, double minimo, String pacoteMeta) {
        Pacote meta = pacotes.stream().filter(p -> p.nome().equals(pacoteMeta)).findFirst()
                .orElse(new Pacote(pacoteMeta, Map.of(), List.of()));
        Contador brMeta = meta.contadores().getOrDefault("BRANCH", Contador.VAZIO);
        boolean atendida = brMeta.razao() >= minimo;
        Map<String, Contador> total = new LinkedHashMap<>();
        for (Pacote p : pacotes) p.contadores().forEach((k, v) -> total.merge(k, v, Contador::mais));

        StringBuilder h = new StringBuilder();
        h.append("""
                <!doctype html>
                <html lang="pt-BR">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Cobertura de testes · KL Club</title>
                <style>
                """).append(CSS).append("""
                </style>
                </head>
                <body>
                <main class="pagina">
                """);

        // Cabeçalho
        h.append("<header><span class=\"rotulo-topo\">backend · cobertura de testes</span>")
                .append("<h1>Quanto do código os testes exercitam</h1>")
                .append("<p class=\"lead\">Gerado no <code>mvn verify</code> a partir do <code>jacoco.xml</code> em ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")))
                .append(". O relatório completo do JaCoCo, com o código linha a linha, está em <a href=\"../jacoco/index.html\">target/site/jacoco</a>.</p></header>");

        // Meta
        h.append("<section class=\"meta ").append(atendida ? "ok" : "falha").append("\" aria-labelledby=\"t-meta\">")
                .append("<div class=\"meta-texto\"><h2 id=\"t-meta\">").append(atendida ? "Meta atendida" : "Meta não atendida").append("</h2>")
                .append("<p>A meta do projeto vale só para a camada <strong>Service</strong>: pelo menos <strong>")
                .append(pct(minimo)).append("</strong> dos <em>branches</em> cobertos. Hoje: <strong>")
                .append(pct(brMeta.razao())).append("</strong> (").append(brMeta.cobertos()).append(" de ").append(brMeta.total())
                .append(").").append(atendida ? "" : " O <code>mvn verify</code> falha enquanto ela não for atingida.").append("</p></div>")
                .append(medidor(brMeta.razao(), minimo)).append("</section>");

        // Resumo das services
        Map<String, Contador> cm = meta.contadores();
        h.append("<section aria-labelledby=\"t-resumo\"><h2 id=\"t-resumo\">Camada Service em números</h2><div class=\"cartoes\">")
                .append(cartao("Linhas", cm.get("LINE"), "Linhas de código executadas por algum teste."))
                .append(cartao("Branches", cm.get("BRANCH"), "Caminhos de <code>if</code>, <code>switch</code> e <code>?:</code>: cada lado de uma decisão conta um."))
                .append(cartao("Métodos", cm.get("METHOD"), "Métodos chamados ao menos uma vez."))
                .append(cartao("Classes", cm.get("CLASS"), "Classes com algum código executado."))
                .append("</div></section>");

        // Por classe da camada Service
        h.append("<section aria-labelledby=\"t-classes\"><h2 id=\"t-classes\">Services, da menos coberta para a mais coberta</h2>")
                .append("<p class=\"nota\">Abra uma service para ver os métodos e as linhas que ainda não têm teste. O número da linha leva ao código no relatório do JaCoCo.</p>");
        List<Arquivo> arquivos = new ArrayList<>(meta.arquivos());
        arquivos.sort(Comparator.comparingDouble((Arquivo a) -> a.contadores().getOrDefault("BRANCH", Contador.VAZIO).razao())
                .thenComparingDouble(a -> a.contadores().getOrDefault("LINE", Contador.VAZIO).razao()));
        h.append("<div class=\"lista\">");
        for (Arquivo a : arquivos) h.append(blocoArquivo(a));
        h.append("</div></section>");

        // Por camada
        h.append("<section aria-labelledby=\"t-camadas\"><h2 id=\"t-camadas\">Todas as camadas</h2>")
                .append("<p class=\"nota\">As outras camadas aparecem para referência e não entram na meta. Controllers, DTOs e Config dependem de testes de integração, que o projeto ainda não tem.</p>")
                .append("<div class=\"tabela\"><table><thead><tr><th scope=\"col\">Camada</th><th scope=\"col\">Linhas</th><th scope=\"col\">Branches</th><th scope=\"col\">Métodos</th></tr></thead><tbody>");
        List<Pacote> ordenados = new ArrayList<>(pacotes);
        List<String> ordem = new ArrayList<>(CAMADAS.keySet());
        ordenados.sort(Comparator.comparingInt(p -> ordem.contains(p.nome()) ? ordem.indexOf(p.nome()) : 99));
        for (Pacote p : ordenados) {
            String[] info = CAMADAS.getOrDefault(p.nome(), new String[]{p.nome().replace('/', '.'), ""});
            boolean ehMeta = p.nome().equals(pacoteMeta);
            h.append("<tr").append(ehMeta ? " class=\"destaque\"" : "").append("><th scope=\"row\"><span class=\"camada\">").append(esc(info[0]))
                    .append(ehMeta ? " <span class=\"selo\">meta</span>" : "").append("</span><span class=\"desc\">").append(esc(info[1])).append("</span></th>")
                    .append(celula(p.contadores().get("LINE"))).append(celula(p.contadores().get("BRANCH"))).append(celula(p.contadores().get("METHOD"))).append("</tr>");
        }
        h.append("<tr class=\"total\"><th scope=\"row\"><span class=\"camada\">Projeto todo</span></th>")
                .append(celula(total.get("LINE"))).append(celula(total.get("BRANCH"))).append(celula(total.get("METHOD"))).append("</tr>");
        h.append("</tbody></table></div></section>");

        // Glossário
        h.append("""
                <section aria-labelledby="t-como"><h2 id="t-como">Como ler</h2><dl class="glossario">
                <div><dt>Coberto</dt><dd>Executado por pelo menos um teste. Cobertura não diz se o teste confere o resultado; ela só mostra o que nunca roda nos testes.</dd></div>
                <div><dt>Branch</dt><dd>Cada caminho de uma decisão. Um <code>if</code> sem <code>else</code> tem dois: entrar e não entrar. Branch perdido é um caminho que nenhum teste percorreu.</dd></div>
                <div><dt>Linha sem teste</dt><dd>Linha que nunca rodou. Linha com branch perdido rodou, mas não por todos os caminhos.</dd></div>
                <div><dt>Onde fica a regra</dt><dd>No <code>pom.xml</code> (<code>jacoco:check</code>, propriedade <code>cobertura.minimo</code>). Os testes ficam em <code>src/test/java</code>, um <code>*ServiceTest</code> por service.</dd></div>
                </dl></section>
                """);
        h.append("</main></body></html>");
        return h.toString();
    }

    static String blocoArquivo(Arquivo a) {
        Contador li = a.contadores().getOrDefault("LINE", Contador.VAZIO);
        Contador br = a.contadores().getOrDefault("BRANCH", Contador.VAZIO);
        Contador me = a.contadores().getOrDefault("METHOD", Contador.VAZIO);
        String classe = a.nome().replace(".java", "");
        String linkBase = "../jacoco/" + a.pacote().replace('/', '.') + "/" + a.nome() + ".html#L";
        StringBuilder h = new StringBuilder();
        h.append("<details class=\"arquivo\"><summary><span class=\"nome-arquivo\">").append(esc(classe)).append("</span>")
                .append("<span class=\"metricas\">").append(mini("linhas", li)).append(mini("branches", br)).append(mini("métodos", me)).append("</span></summary>");
        h.append("<div class=\"detalhe\">");
        List<Metodo> semTeste = a.metodos().stream().filter(m -> m.linhas().cobertos() == 0 && m.linhas().total() > 0).toList();
        List<Metodo> parciais = a.metodos().stream().filter(m -> m.branches().perdidos() > 0 && m.linhas().cobertos() > 0)
                .sorted(Comparator.comparingDouble(m -> m.branches().razao())).toList();
        if (a.problemas().isEmpty() && semTeste.isEmpty()) {
            h.append("<p class=\"tudo-ok\">Tudo coberto: todas as linhas e todos os branches rodam nos testes.</p>");
        } else {
            if (!semTeste.isEmpty()) {
                h.append("<h3>Métodos que nenhum teste chama</h3><ul class=\"itens\">");
                for (Metodo m : semTeste) h.append("<li><code>").append(esc(m.nome())).append("</code> <a href=\"").append(linkBase).append(m.linha()).append("\">linha ").append(m.linha()).append("</a></li>");
                h.append("</ul>");
            }
            if (!parciais.isEmpty()) {
                h.append("<h3>Métodos com caminhos sem teste</h3><ul class=\"itens\">");
                for (Metodo m : parciais) h.append("<li><code>").append(esc(m.nome())).append("</code> ").append(m.branches().perdidos()).append(" de ")
                        .append(m.branches().total()).append(" branches sem teste</li>");
                h.append("</ul>");
            }
            if (!a.problemas().isEmpty()) {
                h.append("<h3>Linhas</h3><ul class=\"linhas\">");
                for (Linha l : a.problemas()) {
                    h.append("<li><a href=\"").append(linkBase).append(l.numero()).append("\">").append(l.numero()).append("</a> ")
                            .append(l.semTeste() ? "<span class=\"tag sem\">nunca roda</span>"
                                    : "<span class=\"tag parcial\">" + l.branchesPerdidos() + " de " + (l.branchesPerdidos() + l.branchesCobertos()) + " caminhos sem teste</span>")
                            .append("</li>");
                }
                h.append("</ul>");
            }
        }
        h.append("</div></details>");
        return h.toString();
    }

    static String cartao(String titulo, Contador c, String explica) {
        if (c == null) c = Contador.VAZIO;
        return "<article class=\"cartao\"><h3>" + titulo + "</h3><p class=\"valor\">" + pct(c.razao()) + "</p>" + barra(c.razao())
                + "<p class=\"fracao\">" + c.cobertos() + " de " + c.total() + "</p><p class=\"explica\">" + explica + "</p></article>";
    }

    static String mini(String rotulo, Contador c) {
        String cls = c.total() == 0 ? "na" : c.razao() >= 0.999 ? "cheio" : c.razao() >= 0.8 ? "bom" : c.razao() >= 0.5 ? "medio" : "baixo";
        return "<span class=\"mini " + cls + "\"><span class=\"mini-rotulo\">" + rotulo + "</span>"
                + (c.total() == 0 ? "—" : pct(c.razao())) + "</span>";
    }

    static String celula(Contador c) {
        if (c == null || c.total() == 0) return "<td class=\"na\">—</td>";
        return "<td><div class=\"celula\"><span class=\"num\">" + pct(c.razao()) + "</span>" + barra(c.razao())
                + "<span class=\"fracao\">" + c.cobertos() + "/" + c.total() + "</span></div></td>";
    }

    static String barra(double r) {
        String cls = r >= 0.999 ? "cheio" : r >= 0.8 ? "bom" : r >= 0.5 ? "medio" : "baixo";
        return "<span class=\"barra " + cls + "\" role=\"img\" aria-label=\"" + pct(r) + " coberto\"><span style=\"width:" + String.format(Locale.ROOT, "%.1f", r * 100) + "%\"></span></span>";
    }

    static String medidor(double r, double minimo) {
        return "<div class=\"medidor\" role=\"img\" aria-label=\"" + pct(r) + " de branches cobertos; meta " + pct(minimo) + "\">"
                + "<span class=\"preenchido\" style=\"width:" + String.format(Locale.ROOT, "%.1f", r * 100) + "%\"></span>"
                + "<span class=\"marca-meta\" style=\"left:" + String.format(Locale.ROOT, "%.1f", minimo * 100) + "%\"><span>meta " + pct(minimo) + "</span></span></div>";
    }

    static String pct(double r) {
        double v = r * 100;
        return (v == Math.floor(v) ? String.format(Locale.ROOT, "%.0f", v) : String.format(Locale.ROOT, "%.1f", v)).replace('.', ',') + "%";
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    static final String CSS = """
            :root {
              --bg: #f4f6f3; --superficie: #ffffff; --texto: #1b2420; --suave: #56625b; --linha: #d4dbd6; --trilho: #e4e9e5;
              --cheio: #1f7a4c; --bom: #3f8f5f; --medio: #b45309; --baixo: #b42318; --acento: #1f7a4c;
              --ok-fundo: #e3f1e8; --falha-fundo: #fdecea;
              --fonte: "IBM Plex Sans", "Segoe UI", system-ui, -apple-system, sans-serif;
              --mono: "IBM Plex Mono", ui-monospace, "Cascadia Mono", Consolas, monospace;
            }
            @media (prefers-color-scheme: dark) { :root {
              --bg: #111613; --superficie: #19201c; --texto: #e3ebe5; --suave: #9aa79f; --linha: #2f3833; --trilho: #26302b;
              --cheio: #4cc38a; --bom: #6fbf8c; --medio: #f0a35c; --baixo: #f97066; --acento: #4cc38a;
              --ok-fundo: #17291f; --falha-fundo: #3a1d1b; color-scheme: dark } }
            * { box-sizing: border-box; }
            body { margin: 0; background: var(--bg); color: var(--texto); font: 15px/1.6 var(--fonte); }
            .pagina { max-width: 1040px; margin: 0 auto; padding: 40px 20px 64px; display: grid; gap: 36px; }
            .pagina > *, section { min-width: 0; }
            header { display: grid; gap: 8px; }
            .rotulo-topo { font: 500 12px/1 var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--acento); }
            h1 { margin: 0; font-size: clamp(26px, 4vw, 34px); line-height: 1.15; }
            h2 { margin: 0 0 12px; font-size: 20px; }
            h3 { margin: 0; font-size: 14px; }
            p { margin: 0; }
            .lead, .nota { color: var(--suave); max-width: 75ch; }
            .nota { margin-bottom: 12px; font-size: 14px; }
            a { color: var(--acento); }
            code { font-family: var(--mono); font-size: .9em; }
            :focus-visible { outline: 2px solid var(--acento); outline-offset: 2px; }

            .meta { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 24px; align-items: center; padding: 20px 24px; border-radius: 12px; }
            .meta.ok { background: var(--ok-fundo); }
            .meta.falha { background: var(--falha-fundo); }
            .meta h2 { margin-bottom: 6px; }
            .meta.ok h2 { color: var(--cheio); }
            .meta.falha h2 { color: var(--baixo); }
            .medidor { position: relative; height: 18px; border-radius: 9px; background: var(--trilho); margin-top: 18px; }
            .medidor .preenchido { position: absolute; inset: 0 auto 0 0; border-radius: 9px; background: var(--cheio); }
            .meta.falha .medidor .preenchido { background: var(--baixo); }
            .marca-meta { position: absolute; top: -6px; bottom: -6px; width: 2px; background: var(--texto); }
            .marca-meta span { position: absolute; bottom: 100%; transform: translateX(-50%); font: 500 11px var(--mono); white-space: nowrap; color: var(--texto); }

            .cartoes { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
            .cartao { background: var(--superficie); border: 1px solid var(--linha); border-radius: 10px; padding: 16px; display: grid; gap: 6px; align-content: start; }
            .cartao .valor { font: 600 30px/1.1 var(--fonte); font-variant-numeric: tabular-nums; }
            .fracao { font: 12px var(--mono); color: var(--suave); font-variant-numeric: tabular-nums; }
            .explica { font-size: 13px; color: var(--suave); }

            .barra { display: block; height: 8px; border-radius: 4px; background: var(--trilho); overflow: hidden; }
            .barra > span { display: block; height: 100%; border-radius: 4px; }
            .barra.cheio > span { background: var(--cheio); } .barra.bom > span { background: var(--bom); }
            .barra.medio > span { background: var(--medio); } .barra.baixo > span { background: var(--baixo); }

            .lista { display: grid; gap: 8px; }
            .arquivo { background: var(--superficie); border: 1px solid var(--linha); border-radius: 10px; }
            .arquivo summary { display: flex; flex-wrap: wrap; gap: 8px 16px; align-items: center; justify-content: space-between; padding: 12px 16px; cursor: pointer; }
            .nome-arquivo { font: 600 14px var(--mono); }
            .metricas { display: flex; flex-wrap: wrap; gap: 8px; }
            .mini { display: inline-flex; align-items: baseline; gap: 6px; padding: 2px 10px; border-radius: 999px; font: 600 13px var(--mono); font-variant-numeric: tabular-nums; background: var(--trilho); }
            .mini-rotulo { font: 400 11px var(--fonte); color: var(--suave); }
            .mini.cheio { color: var(--cheio); } .mini.bom { color: var(--bom); } .mini.medio { color: var(--medio); } .mini.baixo { color: var(--baixo); } .mini.na { color: var(--suave); }
            .detalhe { padding: 4px 16px 16px; display: grid; gap: 10px; border-top: 1px solid var(--linha); }
            .detalhe h3 { margin-top: 8px; }
            .itens, .linhas { margin: 0; padding: 0; list-style: none; display: flex; flex-wrap: wrap; gap: 6px 14px; font-size: 13.5px; }
            .linhas li { display: inline-flex; gap: 6px; align-items: center; }
            .linhas a { font: 600 13px var(--mono); }
            .tag { font-size: 12px; padding: 1px 8px; border-radius: 999px; }
            .tag.sem { background: var(--falha-fundo); color: var(--baixo); }
            .tag.parcial { background: var(--trilho); color: var(--medio); }
            .tudo-ok { color: var(--cheio); font-size: 14px; padding-top: 8px; }

            .tabela { overflow-x: auto; }
            table { width: 100%; border-collapse: collapse; background: var(--superficie); border: 1px solid var(--linha); border-radius: 10px; min-width: 640px; }
            th, td { padding: 10px 14px; border-bottom: 1px solid var(--linha); text-align: left; vertical-align: middle; }
            thead th { font: 600 12px var(--fonte); text-transform: uppercase; letter-spacing: .05em; color: var(--suave); }
            tbody th { font-weight: 400; }
            .camada { display: block; font-weight: 600; }
            .desc { display: block; font-size: 12.5px; color: var(--suave); }
            .selo { font: 600 10.5px var(--mono); color: var(--cheio); background: var(--ok-fundo); padding: 1px 6px; border-radius: 4px; vertical-align: 2px; }
            tr.destaque { background: var(--ok-fundo); }
            tr.total th, tr.total td { border-bottom: 0; font-weight: 600; }
            .celula { display: grid; grid-template-columns: 52px minmax(60px, 1fr) auto; gap: 10px; align-items: center; }
            .celula .num { font: 600 13px var(--mono); font-variant-numeric: tabular-nums; }
            td.na { color: var(--suave); }

            .glossario { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; margin: 0; }
            .glossario div { background: var(--superficie); border: 1px solid var(--linha); border-radius: 10px; padding: 14px 16px; }
            .glossario dt { font-weight: 600; margin-bottom: 4px; }
            .glossario dd { margin: 0; font-size: 14px; color: var(--suave); }

            @media (max-width: 640px) { .meta, .glossario { grid-template-columns: 1fr; } .arquivo summary { flex-direction: column; align-items: flex-start; } }
            @media (prefers-reduced-motion: reduce) { * { transition: none !important; } }
            """;
}
