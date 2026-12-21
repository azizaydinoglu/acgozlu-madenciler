package com.madenciler.oyun;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Oyun veri modelleri ve JSON donusumleri.
 * Tum emojiler Android 5.1 Lollipop (Unicode 6.0) ile %100 uyumludur.
 */
public class GameModels {

    // Android 5.1 Lollipop'ta renkli gorunmesi garanti (Unicode 6.0) avatarlar
    public static final String[] AVATARS = new String[]{
            "\uD83D\uDC31", // Kedi
            "\uD83D\uDC36", // Kopek
            "\uD83D\uDC3C", // Panda
            "\uD83D\uDC35", // Maymun
            "\uD83D\uDC38", // Kurbaga
            "\uD83D\uDC27", // Penguen
            "\uD83D\uDC2F", // Kaplan
            "\uD83D\uDC19", // Ahtapot
            "\uD83D\uDC33", // Balina
            "\uD83D\uDC7D"  // Uzayli
    };

    public static final String[] CAVE_NAMES = new String[]{
            "1. Mağara: Kristal Geçit",
            "2. Mağara: Zümrüt Ormanı",
            "3. Mağara: Alev Tüneli",
            "4. Mağara: Hayalet Mahzeni",
            "5. Mağara: Ejderha Hazinesi"
    };

    public static final String[] TRAP_KINDS = new String[]{
            "LAV", "YILAN", "HAYALET", "BOMBA", "EJDERHA"
    };

    public static String trapEmoji(String kind) {
        if ("LAV".equals(kind)) return "\uD83D\uDD25";       // Ates
        if ("YILAN".equals(kind)) return "\uD83D\uDC0D";     // Yilan
        if ("HAYALET".equals(kind)) return "\uD83D\uDC7B";   // Hayalet
        if ("BOMBA".equals(kind)) return "\uD83D\uDCA3";     // Bomba
        if ("EJDERHA".equals(kind)) return "\uD83D\uDC09";   // Ejderha
        return "\u26A1";
    }

    public static String trapTitle(String kind) {
        if ("LAV".equals(kind)) return "Lav Patlaması";
        if ("YILAN".equals(kind)) return "Zehirli Yılan";
        if ("HAYALET".equals(kind)) return "Mağara Hayaleti";
        if ("BOMBA".equals(kind)) return "Tuzak Bombası";
        if ("EJDERHA".equals(kind)) return "Kızgın Ejderha";
        return "Gizli Tuzak";
    }

    public static class Card {
        public String type;      // GEM, TRAP, CHEST
        public int value;        // Elmas veya Sandik degeri
        public String trapKind;  // Tuzak turu
        public String title;
        public String emoji;

        public Card() {}

        public Card(String type, int value, String trapKind, String title, String emoji) {
            this.type = type;
            this.value = value;
            this.trapKind = trapKind;
            this.title = title;
            this.emoji = emoji;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("type", type != null ? type : "");
            obj.put("value", value);
            obj.put("trapKind", trapKind != null ? trapKind : "");
            obj.put("title", title != null ? title : "");
            obj.put("emoji", emoji != null ? emoji : "");
            return obj;
        }

        public static Card fromJson(JSONObject obj) {
            if (obj == null) return null;
            Card c = new Card();
            c.type = obj.optString("type", "");
            c.value = obj.optInt("value", 0);
            c.trapKind = obj.optString("trapKind", "");
            c.title = obj.optString("title", "");
            c.emoji = obj.optString("emoji", "");
            return c;
        }
    }

    public static class Player {
        public String id;
        public String name;
        public String avatar;
        public long joinedAt;
        public int bankGems;
        public int bagGems;
        public boolean inCave;
        public int continueCount;
        public int safeReturnCount;
        public int crashCount;
        public int chestsWon;
        public int reactionCount;

        public JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("id", id);
            obj.put("name", name);
            obj.put("avatar", avatar);
            obj.put("joinedAt", joinedAt);
            obj.put("bankGems", bankGems);
            obj.put("bagGems", bagGems);
            obj.put("inCave", inCave);
            obj.put("continueCount", continueCount);
            obj.put("safeReturnCount", safeReturnCount);
            obj.put("crashCount", crashCount);
            obj.put("chestsWon", chestsWon);
            obj.put("reactionCount", reactionCount);
            return obj;
        }

        public static Player fromJson(String keyId, JSONObject obj) {
            Player p = new Player();
            p.id = obj.optString("id", keyId);
            p.name = obj.optString("name", "Madenci");
            p.avatar = obj.optString("avatar", AVATARS[0]);
            p.joinedAt = obj.optLong("joinedAt", 0);
            p.bankGems = obj.optInt("bankGems", 0);
            p.bagGems = obj.optInt("bagGems", 0);
            p.inCave = obj.optBoolean("inCave", true);
            p.continueCount = obj.optInt("continueCount", 0);
            p.safeReturnCount = obj.optInt("safeReturnCount", 0);
            p.crashCount = obj.optInt("crashCount", 0);
            p.chestsWon = obj.optInt("chestsWon", 0);
            p.reactionCount = obj.optInt("reactionCount", 0);
            return p;
        }
    }

    public static class PlayerAction {
        public int step;
        public String type;   // DRAW_CARD, DECISION
        public String choice; // CONTINUE, RETURN

        public JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("step", step);
            obj.put("type", type != null ? type : "");
            obj.put("choice", choice != null ? choice : "");
            return obj;
        }

        public static PlayerAction fromJson(JSONObject obj) {
            if (obj == null) return null;
            PlayerAction a = new PlayerAction();
            a.step = obj.optInt("step", 0);
            a.type = obj.optString("type", "");
            a.choice = obj.optString("choice", "");
            return a;
        }
    }

    public static class Reaction {
        public long ts;
        public String senderId;
        public String senderName;
        public String senderAvatar;
        public String emoji;
        public String text;

        public JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("ts", ts);
            obj.put("senderId", senderId != null ? senderId : "");
            obj.put("senderName", senderName != null ? senderName : "");
            obj.put("senderAvatar", senderAvatar != null ? senderAvatar : "");
            obj.put("emoji", emoji != null ? emoji : "");
            obj.put("text", text != null ? text : "");
            return obj;
        }

        public static Reaction fromJson(JSONObject obj) {
            if (obj == null) return null;
            Reaction r = new Reaction();
            r.ts = obj.optLong("ts", 0);
            r.senderId = obj.optString("senderId", "");
            r.senderName = obj.optString("senderName", "");
            r.senderAvatar = obj.optString("senderAvatar", "");
            r.emoji = obj.optString("emoji", "");
            r.text = obj.optString("text", "");
            return r;
        }
    }

    public static class RoomState {
        public String hostId = "";
        public String phase = "LOBBY"; // LOBBY, WAIT_DRAW, DECISION, REVEAL, ROUND_END, GAME_OVER
        public int round = 0;
        public int step = 1;
        public String torchLeaderId = "";
        public int torchIndex = 0;
        public int floorGems = 0;
        public List<Integer> floorChests = new ArrayList<>();
        public List<String> activeTraps = new ArrayList<>();
        public List<String> removedTraps = new ArrayList<>();
        public List<Card> deck = new ArrayList<>();
        public List<Card> openedCards = new ArrayList<>();
        public Card lastCard = null;
        public String headline = "";
        public String subline = "";
        public String revealSummary = "";
        public boolean collapsed = false;
        public long revealUntil = 0;
        public Map<String, Player> players = new LinkedHashMap<>();

        public List<Player> getOrderedPlayers() {
            List<Player> list = new ArrayList<>(players.values());
            Collections.sort(list, new Comparator<Player>() {
                @Override
                public int compare(Player a, Player b) {
                    int cmp = Long.compare(a.joinedAt, b.joinedAt);
                    if (cmp != 0) return cmp;
                    return a.id.compareTo(b.id);
                }
            });
            return list;
        }

        public List<Player> getInCavePlayers() {
            List<Player> list = new ArrayList<>();
            for (Player p : getOrderedPlayers()) {
                if (p.inCave) list.add(p);
            }
            return list;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("hostId", hostId);
            obj.put("phase", phase);
            obj.put("round", round);
            obj.put("step", step);
            obj.put("torchLeaderId", torchLeaderId);
            obj.put("torchIndex", torchIndex);
            obj.put("floorGems", floorGems);

            JSONArray chestsArr = new JSONArray();
            for (Integer c : floorChests) chestsArr.put(c);
            obj.put("floorChests", chestsArr);

            JSONArray trapsArr = new JSONArray();
            for (String t : activeTraps) trapsArr.put(t);
            obj.put("activeTraps", trapsArr);

            JSONArray remArr = new JSONArray();
            for (String t : removedTraps) remArr.put(t);
            obj.put("removedTraps", remArr);

            JSONArray deckArr = new JSONArray();
            for (Card c : deck) deckArr.put(c.toJson());
            obj.put("deck", deckArr);

            JSONArray openedArr = new JSONArray();
            for (Card c : openedCards) openedArr.put(c.toJson());
            obj.put("openedCards", openedArr);

            if (lastCard != null) {
                obj.put("lastCard", lastCard.toJson());
            } else {
                obj.put("lastCard", JSONObject.NULL);
            }

            obj.put("headline", headline);
            obj.put("subline", subline);
            obj.put("revealSummary", revealSummary);
            obj.put("collapsed", collapsed);
            obj.put("revealUntil", revealUntil);

            JSONObject playersObj = new JSONObject();
            for (Map.Entry<String, Player> entry : players.entrySet()) {
                playersObj.put(entry.getKey(), entry.getValue().toJson());
            }
            obj.put("players", playersObj);
            return obj;
        }

        public static RoomState fromJson(JSONObject obj) {
            RoomState s = new RoomState();
            if (obj == null) return s;
            s.hostId = obj.optString("hostId", "");
            s.phase = obj.optString("phase", "LOBBY");
            s.round = obj.optInt("round", 0);
            s.step = obj.optInt("step", 1);
            s.torchLeaderId = obj.optString("torchLeaderId", "");
            s.torchIndex = obj.optInt("torchIndex", 0);
            s.floorGems = obj.optInt("floorGems", 0);

            JSONArray chestsArr = obj.optJSONArray("floorChests");
            if (chestsArr != null) {
                for (int i = 0; i < chestsArr.length(); i++) {
                    s.floorChests.add(chestsArr.optInt(i, 0));
                }
            }

            JSONArray trapsArr = obj.optJSONArray("activeTraps");
            if (trapsArr != null) {
                for (int i = 0; i < trapsArr.length(); i++) {
                    s.activeTraps.add(trapsArr.optString(i, ""));
                }
            }

            JSONArray remArr = obj.optJSONArray("removedTraps");
            if (remArr != null) {
                for (int i = 0; i < remArr.length(); i++) {
                    s.removedTraps.add(remArr.optString(i, ""));
                }
            }

            JSONArray deckArr = obj.optJSONArray("deck");
            if (deckArr != null) {
                for (int i = 0; i < deckArr.length(); i++) {
                    Card c = Card.fromJson(deckArr.optJSONObject(i));
                    if (c != null) s.deck.add(c);
                }
            }

            JSONArray openedArr = obj.optJSONArray("openedCards");
            if (openedArr != null) {
                for (int i = 0; i < openedArr.length(); i++) {
                    Card c = Card.fromJson(openedArr.optJSONObject(i));
                    if (c != null) s.openedCards.add(c);
                }
            }

            s.lastCard = Card.fromJson(obj.optJSONObject("lastCard"));
            s.headline = obj.optString("headline", "");
            s.subline = obj.optString("subline", "");
            s.revealSummary = obj.optString("revealSummary", "");
            s.collapsed = obj.optBoolean("collapsed", false);
            s.revealUntil = obj.optLong("revealUntil", 0);

            JSONObject playersObj = obj.optJSONObject("players");
            if (playersObj != null) {
                Iterator<String> keys = playersObj.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    JSONObject pObj = playersObj.optJSONObject(key);
                    if (pObj != null) {
                        s.players.put(key, Player.fromJson(key, pObj));
                    }
                }
            }
            return s;
        }
    }

    public static class RoomSnapshot {
        public RoomState state;
        public Map<String, Player> lobbyPlayers = new LinkedHashMap<>();
        public Map<String, PlayerAction> actions = new LinkedHashMap<>();
        public Reaction latestReaction = null;

        public static RoomSnapshot fromJson(JSONObject root) {
            RoomSnapshot snap = new RoomSnapshot();
            if (root == null) return snap;

            JSONObject stateObj = root.optJSONObject("state");
            if (stateObj != null) {
                snap.state = RoomState.fromJson(stateObj);
            }

            JSONObject lobbyObj = root.optJSONObject("lobbyPlayers");
            if (lobbyObj != null) {
                Iterator<String> keys = lobbyObj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    JSONObject pObj = lobbyObj.optJSONObject(k);
                    if (pObj != null) {
                        snap.lobbyPlayers.put(k, Player.fromJson(k, pObj));
                    }
                }
            }

            JSONObject actObj = root.optJSONObject("actions");
            if (actObj != null) {
                Iterator<String> keys = actObj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    JSONObject aObj = actObj.optJSONObject(k);
                    if (aObj != null) {
                        snap.actions.put(k, PlayerAction.fromJson(aObj));
                    }
                }
            }

            JSONObject reactObj = root.optJSONObject("reaction");
            if (reactObj != null) {
                snap.latestReaction = Reaction.fromJson(reactObj);
            }
            return snap;
        }
    }
}
