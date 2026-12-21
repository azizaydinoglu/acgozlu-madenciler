package com.madenciler.oyun;

import com.madenciler.oyun.GameModels.Card;
import com.madenciler.oyun.GameModels.Player;
import com.madenciler.oyun.GameModels.PlayerAction;
import com.madenciler.oyun.GameModels.RoomState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Acgozlu Madenciler oyun kurallari motoru (Host tablet tarafindan yurutulur).
 * 4-7 oyuncu (veya 2-8 dinamik), 5 magara, 100-1000 elmas ve 10'un kati paylasim.
 */
public class GameEngine {

    public static final int TOTAL_ROUNDS = 5;

    // Cocuklarin cok sevdigi yuksek ve okunmasi kolay elmas degerleri
    private static final int[] GEM_VALUES = new int[]{
            100, 150, 200, 250, 300, 350, 400, 450, 500, 550, 600, 700, 750, 850, 1000
    };

    public static RoomState createLobby(String hostId) {
        RoomState s = new RoomState();
        s.hostId = hostId;
        s.phase = "LOBBY";
        s.round = 0;
        s.step = 1;
        s.headline = "Madenciler Lobiye Katılıyor...";
        s.subline = "Herkes odaya girdiğinde Oda Kurucu oyunu başlatabilir!";
        return s;
    }

    public static void startNewGame(RoomState state, Map<String, Player> lobbyPlayers) {
        state.players.clear();
        for (Map.Entry<String, Player> e : lobbyPlayers.entrySet()) {
            Player src = e.getValue();
            Player p = new Player();
            p.id = src.id;
            p.name = src.name;
            p.avatar = src.avatar;
            p.joinedAt = src.joinedAt;
            p.bankGems = 0;
            p.bagGems = 0;
            p.inCave = true;
            p.continueCount = 0;
            p.safeReturnCount = 0;
            p.crashCount = 0;
            p.chestsWon = 0;
            p.reactionCount = 0;
            state.players.put(p.id, p);
        }
        state.round = 0;
        state.torchIndex = 0;
        state.removedTraps.clear();
        startNextRound(state);
    }

    public static void startNextRound(RoomState state) {
        state.round += 1;
        if (state.round > TOTAL_ROUNDS) {
            state.phase = "GAME_OVER";
            state.step += 1;
            state.headline = "\uD83C\uDFC6 OYUN BİTTİ! ŞAMPİYONLAR PODYUMU!";
            state.subline = "5 mağaranın tamamı keşfedildi!";
            return;
        }

        for (Player p : state.players.values()) {
            p.inCave = true;
            p.bagGems = 0;
        }
        state.floorGems = 0;
        state.floorChests.clear();
        state.activeTraps.clear();
        state.openedCards.clear();
        state.lastCard = null;
        state.collapsed = false;
        state.revealSummary = "";
        state.deck = buildDeckForRound(state.round, state.removedTraps);

        pickNextTorchLeader(state);

        Player leader = state.players.get(state.torchLeaderId);
        String leaderLabel = leader != null ? (leader.avatar + " " + leader.name) : "Meşale Lideri";

        state.phase = "WAIT_DRAW";
        state.step += 1;
        state.headline = GameModels.CAVE_NAMES[state.round - 1];
        state.subline = "Sıra " + leaderLabel + " oyuncusunda — Kartı açsın!";
    }

    private static List<Card> buildDeckForRound(int round, List<String> removedTraps) {
        List<Card> deck = new ArrayList<>();

        // 15 Elmas karti
        for (int v : GEM_VALUES) {
            deck.add(new Card("GEM", v, "", v + " Elmas", "\uD83D\uDC8E"));
        }

        // 5 tuzak turu x 3 adet (onceki turlarda coken tuzaklardan en fazla 1 tane eksilir)
        for (String kind : GameModels.TRAP_KINDS) {
            int removedCount = 0;
            for (String r : removedTraps) {
                if (kind.equals(r)) removedCount++;
            }
            int copies = Math.max(2, 3 - Math.min(1, removedCount));
            for (int i = 0; i < copies; i++) {
                deck.add(new Card("TRAP", 0, kind, GameModels.trapTitle(kind), GameModels.trapEmoji(kind)));
            }
        }

        // Her magaraya ozel 1 Altin Sandik (Tek basina donene bonus!)
        int chestValue = (round <= 3) ? 1000 : (round == 4 ? 1500 : 2000);
        String chestTitle = (round <= 3) ? "Altın Sandık" : (round == 4 ? "Kraliyet Sandığı" : "Ejderha Tacı");
        deck.add(new Card("CHEST", chestValue, "", chestTitle, "\uD83D\uDC51"));

        Collections.shuffle(deck);
        return deck;
    }

    private static void pickNextTorchLeader(RoomState state) {
        List<Player> inCave = state.getInCavePlayers();
        if (inCave.isEmpty()) {
            state.torchLeaderId = "";
            return;
        }
        int idx = state.torchIndex % inCave.size();
        state.torchLeaderId = inCave.get(idx).id;
        state.torchIndex = (idx + 1) % inCave.size();
    }

    public static void drawNextCard(RoomState state) {
        List<Player> inCave = state.getInCavePlayers();
        if (inCave.isEmpty()) {
            state.phase = "ROUND_END";
            state.step += 1;
            return;
        }

        if (state.deck.isEmpty()) {
            // Deste biterse herkes cantasindaki elmaslarla guvenle doner
            for (Player p : inCave) {
                p.bankGems += p.bagGems;
                p.bagGems = 0;
                p.inCave = false;
                p.safeReturnCount++;
            }
            state.phase = "ROUND_END";
            state.step += 1;
            state.headline = "\uD83C\uDF89 MAĞARA TAMAMEN TEMİZLENDİ!";
            state.subline = "İçerideki herkes çantasındaki elmasları güvenle kasasına aldı!";
            return;
        }

        Card card = state.deck.remove(0);
        state.openedCards.add(card);
        state.lastCard = card;

        if ("GEM".equals(card.type)) {
            int count = inCave.size();
            int share = calculateCleanShare(card.value, count);
            int remainder = card.value - (share * count);

            for (Player p : inCave) {
                p.bagGems += share;
            }
            state.floorGems += remainder;

            state.phase = "DECISION";
            state.step += 1;
            state.headline = "\uD83D\uDC8E " + card.value + " ELMAS BULUNDU!";
            if (remainder > 0) {
                state.subline = "Herkese +" + share + " elmas! Yere +" + remainder + " kaldı (Yerde toplam: " + state.floorGems + ")";
            } else {
                state.subline = "Tam bölündü! İçerideki herkese +" + share + " elmas!";
            }
        } else if ("CHEST".equals(card.type)) {
            state.floorChests.add(card.value);
            state.phase = "DECISION";
            state.step += 1;
            state.headline = "\uD83D\uDC51 " + card.title.toUpperCase() + " (" + card.value + " ELMAS)!";
            state.subline = "Hazine yere düştü! Kampa TEK BAŞINA dönen hepsini kapar!";
        } else if ("TRAP".equals(card.type)) {
            if (state.activeTraps.contains(card.trapKind)) {
                // AYNI TUZAK 2. KEZ CIKTI -> MAGARA COKTU!
                state.collapsed = true;
                state.removedTraps.add(card.trapKind);
                StringBuilder victims = new StringBuilder();
                for (int i = 0; i < inCave.size(); i++) {
                    Player p = inCave.get(i);
                    p.bagGems = 0;
                    p.inCave = false;
                    p.crashCount++;
                    if (i > 0) victims.append(", ");
                    victims.append(p.avatar).append(" ").append(p.name);
                }
                state.phase = "ROUND_END";
                state.step += 1;
                state.headline = "\uD83D\uDCA3 MAĞARA ÇÖKTÜ! 2. " + card.title + "!";
                state.subline = "Çantalarını kaybedenler: " + victims.toString();
            } else {
                // 1. KEZ CIKTI -> UYARI!
                state.activeTraps.add(card.trapKind);
                state.phase = "DECISION";
                state.step += 1;
                state.headline = card.emoji + " DİKKAT! " + card.title + "!";
                state.subline = "1. tehlike görüldü! Aynı tuzak bir daha çıkarsa mağara çöker!";
            }
        }
    }

    /**
     * 9 yas cocuklarin kafadan kolayca toplayabilmesi icin 10'un kati paylasim.
     */
    public static int calculateCleanShare(int totalGems, int playerCount) {
        if (playerCount <= 0) return 0;
        int raw = totalGems / playerCount;
        if (raw >= 10) {
            return (raw / 10) * 10;
        }
        return raw;
    }

    public static boolean allDecisionsReady(RoomState state, Map<String, PlayerAction> actions) {
        List<Player> inCave = state.getInCavePlayers();
        if (inCave.isEmpty()) return true;
        for (Player p : inCave) {
            PlayerAction a = actions.get(p.id);
            if (a == null || a.step != state.step || !"DECISION".equals(a.type)) {
                return false;
            }
        }
        return true;
    }

    public static void resolveDecisions(RoomState state, Map<String, PlayerAction> actions, boolean forceMissingContinue) {
        List<Player> inCave = state.getInCavePlayers();
        List<Player> returners = new ArrayList<>();
        List<Player> continuers = new ArrayList<>();

        for (Player p : inCave) {
            PlayerAction a = actions.get(p.id);
            boolean wantsReturn = (a != null && a.step == state.step
                    && "DECISION".equals(a.type) && "RETURN".equals(a.choice));
            if (wantsReturn) {
                returners.add(p);
            } else {
                continuers.add(p);
            }
        }

        StringBuilder summary = new StringBuilder();
        if (!returners.isEmpty()) {
            int floorShare = calculateCleanShare(state.floorGems, returners.size());
            int floorLeft = state.floorGems - (floorShare * returners.size());
            state.floorGems = floorLeft;

            int chestBonus = 0;
            if (returners.size() == 1 && !state.floorChests.isEmpty()) {
                for (Integer c : state.floorChests) chestBonus += c;
                returners.get(0).chestsWon += state.floorChests.size();
                state.floorChests.clear();
            }

            summary.append("\u26FA Kampa dönenler: ");
            for (int i = 0; i < returners.size(); i++) {
                Player p = returners.get(i);
                int gained = p.bagGems + floorShare + chestBonus;
                p.bankGems += gained;
                p.bagGems = 0;
                p.inCave = false;
                p.safeReturnCount++;

                if (i > 0) summary.append(", ");
                summary.append(p.avatar).append(" ").append(p.name)
                        .append(" (+").append(gained).append(" \uD83D\uDC8E)");
            }
            if (chestBonus > 0) {
                summary.append(" — \uD83D\uDC51 TEK BAŞINA ALTIN SANDIK KAPTI!");
            }
        } else {
            summary.append("\uD83D\uDD25 KİMSE KAÇMADI! Tüm madenciler cesurca ilerliyor!");
        }

        for (Player p : continuers) {
            p.continueCount++;
        }

        state.revealSummary = summary.toString();

        if (continuers.isEmpty()) {
            state.phase = "ROUND_END";
            state.step += 1;
            state.headline = "\u26FA HERKES GÜVENLE KAMPA DÖNDÜ!";
            state.subline = state.revealSummary;
        } else {
            pickNextTorchLeader(state);
            state.phase = "REVEAL";
            state.step += 1;
            state.headline = returners.isEmpty() ? "\uD83D\uDD25 CESUR MADENCİLER!" : "\u26FA KARARLAR AÇIKLANDI!";
            state.subline = state.revealSummary;
            state.revealUntil = System.currentTimeMillis() + 3200;
        }
    }

    public static void finishReveal(RoomState state) {
        Player leader = state.players.get(state.torchLeaderId);
        String leaderLabel = leader != null ? (leader.avatar + " " + leader.name) : "Meşale Lideri";
        state.phase = "WAIT_DRAW";
        state.step += 1;
        state.headline = GameModels.CAVE_NAMES[Math.max(0, Math.min(state.round - 1, GameModels.CAVE_NAMES.length - 1))];
        state.subline = "Meşale sırası: " + leaderLabel + " — Yeni kartı açsın!";
    }

    public static List<Player> getLeaderboard(RoomState state) {
        List<Player> list = new ArrayList<>(state.players.values());
        Collections.sort(list, new Comparator<Player>() {
            @Override
            public int compare(Player a, Player b) {
                int cmp = Integer.compare(b.bankGems, a.bankGems);
                if (cmp != 0) return cmp;
                return Integer.compare(b.chestsWon, a.chestsWon);
            }
        });
        return list;
    }

    public static String getFunBadgeForPlayer(Player target, List<Player> allPlayers) {
        if (allPlayers.isEmpty()) return "\u2B50 Süper Madenci";

        Player topGems = allPlayers.get(0);
        Player topBrave = allPlayers.get(0);
        Player topSafe = allPlayers.get(0);
        Player topCrash = allPlayers.get(0);
        Player topChest = allPlayers.get(0);

        for (Player p : allPlayers) {
            if (p.bankGems > topGems.bankGems) topGems = p;
            if (p.continueCount > topBrave.continueCount) topBrave = p;
            if (p.safeReturnCount > topSafe.safeReturnCount) topSafe = p;
            if (p.crashCount > topCrash.crashCount) topCrash = p;
            if (p.chestsWon > topChest.chestsWon) topChest = p;
        }

        if (target.id.equals(topGems.id)) return "\uD83C\uDFC6 Elmas Kralı";
        if (target.chestsWon > 0 && target.id.equals(topChest.id)) return "\uD83D\uDC51 Hazine Avcısı";
        if (target.continueCount > 0 && target.id.equals(topBrave.id)) return "\uD83D\uDD25 En Cesur Madenci";
        if (target.safeReturnCount > 0 && target.id.equals(topSafe.id)) return "\u26FA Akıllı Stratejist";
        if (target.crashCount > 0 && target.id.equals(topCrash.id)) return "\uD83D\uDCA3 Şanssız Kâşif";
        return "\uD83C\uDF1F Yıldız Madenci";
    }
}
