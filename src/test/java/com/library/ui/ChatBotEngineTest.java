package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChatBotEngineTest {

    private final ChatBotEngine engine = new ChatBotEngine();

    @Test
    void startShowsFourMainTopics() {
        ChatBotEngine.Reply reply = engine.start();

        assertThat(reply.options()).extracting(ChatBotEngine.Option::target)
                .containsExactly("app", "loans", "rec", "account");
        assertThat(reply.action()).isEqualTo(ChatBotEngine.Action.NONE);
    }

    @Test
    void everyOptionTargetLeadsToAReply() {
        List<String> queue = new java.util.ArrayList<>(List.of("menu"));
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (!queue.isEmpty()) {
            String target = queue.remove(0);
            if (!seen.add(target)) {
                continue;
            }
            ChatBotEngine.Reply reply = engine.select(target);
            assertThat(reply.messages()).as(target).isNotEmpty();
            reply.options().forEach(option -> queue.add(option.target()));
        }
        assertThat(seen).contains("rec.scifi", "loans.fine", "account.password", "app.shortcuts");
    }

    @Test
    void genreSelectionRequestsRecommendation() {
        ChatBotEngine.Reply reply = engine.select("rec.scifi");

        assertThat(reply.action()).isEqualTo(ChatBotEngine.Action.RECOMMEND);
        assertThat(reply.keywords()).containsExactly("bilim kurgu");
        assertThat(engine.select("rec.any").keywords()).isEmpty();
    }

    @Test
    void freeTextIsRoutedToTopics() {
        assertThat(engine.ask("Bilim kurgu okumak istiyorum").keywords()).containsExactly("bilim kurgu");
        assertThat(engine.ask("kitabı nasıl İADE ederim").messages().get(0)).contains("İade Al");
        assertThat(engine.ask("Şifremi unuttum").messages().get(0)).contains("Şifremi değiştir");
        assertThat(engine.ask("gecikme cezası ne kadar").messages().get(0)).contains("2,00");
    }

    @Test
    void unknownTextFallsBackToMenu() {
        ChatBotEngine.Reply reply = engine.ask("xyzzy");

        assertThat(reply.options()).hasSize(4);
        assertThat(reply.messages().get(0)).contains("anlayamadım");
    }

    @Test
    void catalogActionAndUnknownTargets() {
        assertThat(engine.select("act.catalog").action()).isEqualTo(ChatBotEngine.Action.OPEN_CATALOG);
        assertThat(engine.select("???").options()).hasSize(4);
        assertThat(engine.select(null).options()).hasSize(4);
    }

    @Test
    void statsQuestionsRequestLiveNumbers() {
        assertThat(engine.ask("Kaç kitap var?").action()).isEqualTo(ChatBotEngine.Action.STATS);
        assertThat(engine.ask("kaç gecikmiş iade var").action()).isEqualTo(ChatBotEngine.Action.STATS);
        assertThat(engine.ask("istatistikleri göster").action()).isEqualTo(ChatBotEngine.Action.STATS);
    }

    @Test
    void searchQuestionsExtractTheTerm() {
        assertThat(engine.ask("Suç ve Ceza var mı?").keywords()).containsExactly("suç ve ceza");
        assertThat(engine.ask("Sefiller kitabı var mı").keywords()).containsExactly("sefiller");
        assertThat(engine.ask("ara tolstoy").keywords()).containsExactly("tolstoy");
        assertThat(engine.ask("dostoyevski ara").action()).isEqualTo(ChatBotEngine.Action.SEARCH);
        assertThat(ChatBotEngine.searchTerm("merhaba nasılsın")).isNull();
        assertThat(ChatBotEngine.searchTerm("x var mı")).isNull();
    }

    @Test
    void managementReportAndPaletteTopicsAreReachable() {
        assertThat(engine.ask("yeni kitap nasıl eklerim").messages().get(0)).contains("Yeni Kitap");
        assertThat(engine.ask("üye ekle").messages().get(0)).contains("Katalog ekranında");
        assertThat(engine.ask("CSV nasıl alırım").messages().get(0)).contains("Raporlar ekranı");
        assertThat(engine.ask("komut paleti nedir").messages().get(0)).contains("Ctrl+K");
        assertThat(engine.select("app").options()).extracting(ChatBotEngine.Option::target)
                .contains("app.palette", "app.manage", "app.reports");
    }
}
