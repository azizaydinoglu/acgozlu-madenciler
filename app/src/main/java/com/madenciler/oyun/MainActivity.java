package com.madenciler.oyun;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.madenciler.oyun.GameModels.Card;
import com.madenciler.oyun.GameModels.Player;
import com.madenciler.oyun.GameModels.PlayerAction;
import com.madenciler.oyun.GameModels.Reaction;
import com.madenciler.oyun.GameModels.RoomSnapshot;
import com.madenciler.oyun.GameModels.RoomState;

import org.json.JSONObject;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Acgozlu Madenciler - Ana Ekran ve Tum Oyun Akisi.
 * General Mobile E-Tab 5 (Android 5.1 Lollipop) yatay tablet deneyimi icin optimize edilmistir.
 */
public class MainActivity extends AppCompatActivity {

    private static final long POLL_INTERVAL_MS = 850;

    // Paneller
    private View rootContainer, panelHome, panelLobby, panelGame, panelGameOver;
    private CaveCardView caveCardView;
    private ParticleOverlayView particleOverlay;
    private AnimatorSet torchPulseAnim;

    // 5 magara icin ozel arka plan renkleri
    private static final int[] CAVE_BG_COLORS = new int[]{
            Color.parseColor("#13172B"), // 1. Kristal Gecit
            Color.parseColor("#102620"), // 2. Zumrut Ormani
            Color.parseColor("#2B1418"), // 3. Alev Tuneli
            Color.parseColor("#1E1233"), // 4. Hayalet Mahzeni
            Color.parseColor("#2B1E0E")  // 5. Ejderha Hazinesi
    };

    // Giris
    private TextView tvFirebaseStatus, tvHomeStatus;
    private EditText etPlayerName, etRoomCode;
    private LinearLayout layoutAvatarsRow1, layoutAvatarsRow2;
    private Button btnMuteHome, btnMuteGame;
    private final Button[] avatarButtons = new Button[GameModels.AVATARS.length];
    private int selectedAvatarIndex = 0;

    // Lobi
    private TextView tvLobbyCode, tvLobbyCount, tvLobbyWaiting;
    private LinearLayout layoutLobbyPlayers;
    private Button btnStartGame;

    // Oyun
    private TextView tvCaveTitle, tvFloorStats, tvActiveTraps, tvReactionBanner;
    private LinearLayout cardStage, layoutDecisionButtons, layoutCheerPanel, layoutPlayersList;
    private TextView tvHeadline, tvSubline, tvHistoryStrip, tvActionHint, tvMyVaultBanner;
    private Button btnDrawCard, btnContinue, btnReturn, btnNextRound, btnHostForce;

    // Podyum
    private LinearLayout layoutPodiumList;
    private Button btnPlayAgain;

    // Oyun / Ag Durumu
    private FirebaseClient firebase;
    private SoundEffects sounds;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private String myPlayerId;
    private String currentRoomCode = null;
    private boolean isHost = false;
    private boolean pollingActive = false;
    private boolean pollInFlight = false;
    private boolean hostWriteInFlight = false;

    private RoomSnapshot latestSnapshot = null;
    private int lastSentDecisionStep = -1;
    private String lastSentChoice = "";
    private int lastSoundStep = -1;
    private long lastReactionTs = 0;
    private long lastReactionShownAt = 0;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!pollingActive || currentRoomCode == null) return;
            fetchRoomSnapshot();
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        myPlayerId = FirebaseConfig.getOrCreatePlayerId(this);
        firebase = new FirebaseClient(FirebaseConfig.getBaseUrl(this));
        sounds = new SoundEffects();

        bindViews();
        setupAvatarPicker();
        setupClickListeners();
        refreshFirebaseStatusBadge();

        etPlayerName.setText(FirebaseConfig.getSavedName(this));
        selectAvatar(FirebaseConfig.getSavedAvatarIndex(this));
        showPanel("HOME");
    }

    private void bindViews() {
        rootContainer = findViewById(R.id.rootContainer);
        panelHome = findViewById(R.id.panelHome);
        panelLobby = findViewById(R.id.panelLobby);
        panelGame = findViewById(R.id.panelGame);
        panelGameOver = findViewById(R.id.panelGameOver);
        caveCardView = findViewById(R.id.caveCardView);
        particleOverlay = findViewById(R.id.particleOverlay);

        tvFirebaseStatus = findViewById(R.id.tvFirebaseStatus);
        tvHomeStatus = findViewById(R.id.tvHomeStatus);
        etPlayerName = findViewById(R.id.etPlayerName);
        etRoomCode = findViewById(R.id.etRoomCode);
        layoutAvatarsRow1 = findViewById(R.id.layoutAvatarsRow1);
        layoutAvatarsRow2 = findViewById(R.id.layoutAvatarsRow2);
        btnMuteHome = findViewById(R.id.btnMuteHome);

        tvLobbyCode = findViewById(R.id.tvLobbyCode);
        tvLobbyCount = findViewById(R.id.tvLobbyCount);
        tvLobbyWaiting = findViewById(R.id.tvLobbyWaiting);
        layoutLobbyPlayers = findViewById(R.id.layoutLobbyPlayers);
        btnStartGame = findViewById(R.id.btnStartGame);

        tvCaveTitle = findViewById(R.id.tvCaveTitle);
        tvFloorStats = findViewById(R.id.tvFloorStats);
        tvActiveTraps = findViewById(R.id.tvActiveTraps);
        tvReactionBanner = findViewById(R.id.tvReactionBanner);
        cardStage = findViewById(R.id.cardStage);
        layoutDecisionButtons = findViewById(R.id.layoutDecisionButtons);
        layoutCheerPanel = findViewById(R.id.layoutCheerPanel);
        layoutPlayersList = findViewById(R.id.layoutPlayersList);
        tvHeadline = findViewById(R.id.tvHeadline);
        tvSubline = findViewById(R.id.tvSubline);
        tvHistoryStrip = findViewById(R.id.tvHistoryStrip);
        tvActionHint = findViewById(R.id.tvActionHint);
        tvMyVaultBanner = findViewById(R.id.tvMyVaultBanner);
        btnDrawCard = findViewById(R.id.btnDrawCard);
        btnContinue = findViewById(R.id.btnContinue);
        btnReturn = findViewById(R.id.btnReturn);
        btnNextRound = findViewById(R.id.btnNextRound);
        btnHostForce = findViewById(R.id.btnHostForce);
        btnMuteGame = findViewById(R.id.btnMuteGame);

        layoutPodiumList = findViewById(R.id.layoutPodiumList);
        btnPlayAgain = findViewById(R.id.btnPlayAgain);
    }

    private void setupAvatarPicker() {
        layoutAvatarsRow1.removeAllViews();
        layoutAvatarsRow2.removeAllViews();

        for (int i = 0; i < GameModels.AVATARS.length; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setText(GameModels.AVATARS[i]);
            btn.setTextSize(26f);
            btn.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(58), 1f);
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            btn.setLayoutParams(lp);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sounds.playClick();
                    selectAvatar(idx);
                }
            });
            avatarButtons[i] = btn;
            if (i < 5) layoutAvatarsRow1.addView(btn);
            else layoutAvatarsRow2.addView(btn);
        }
    }

    private void selectAvatar(int index) {
        if (index < 0 || index >= GameModels.AVATARS.length) index = 0;
        selectedAvatarIndex = index;
        FirebaseConfig.saveAvatarIndex(this, index);
        for (int i = 0; i < avatarButtons.length; i++) {
            avatarButtons[i].setBackgroundResource(
                    i == selectedAvatarIndex ? R.drawable.bg_card_gold : R.drawable.bg_pill
            );
        }
    }

    private void setupClickListeners() {
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                showFirebaseUrlDialog();
            }
        });

        View.OnClickListener muteToggle = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.toggleMute();
                String icon = sounds.isMuted() ? "\uD83D\uDD07" : "\uD83D\uDD0A";
                btnMuteHome.setText(icon);
                btnMuteGame.setText(icon);
            }
        };
        btnMuteHome.setOnClickListener(muteToggle);
        btnMuteGame.setOnClickListener(muteToggle);

        findViewById(R.id.btnCreateRoom).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                createRoom();
            }
        });

        findViewById(R.id.btnJoinRoom).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                joinRoom();
            }
        });

        findViewById(R.id.btnLeaveLobby).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                leaveRoomToHome();
            }
        });

        findViewById(R.id.btnLeaveGame).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                confirmLeaveGame();
            }
        });

        findViewById(R.id.btnBackHome).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                leaveRoomToHome();
            }
        });

        btnStartGame.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                hostStartGame();
            }
        });

        btnDrawCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                sendDrawCardAction();
            }
        });

        btnContinue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                sendDecisionAction("CONTINUE");
            }
        });

        btnReturn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                sendDecisionAction("RETURN");
            }
        });

        btnNextRound.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                hostAdvanceNextRound();
            }
        });

        btnHostForce.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                hostForceAdvance();
            }
        });

        btnPlayAgain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sounds.playClick();
                hostStartGame();
            }
        });

        // Tezahurat butonlari
        findViewById(R.id.btnCheer1).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendReaction("\uD83D\uDE31", "Kaçın!"); }
        });
        findViewById(R.id.btnCheer2).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendReaction("\uD83D\uDE02", "Cesursan devam et!"); }
        });
        findViewById(R.id.btnCheer3).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendReaction("\uD83D\uDD25", "Tuzak geliyor!"); }
        });
        findViewById(R.id.btnCheer4).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendReaction("\uD83D\uDC4F", "Helal olsun!"); }
        });
    }

    private void refreshFirebaseStatusBadge() {
        if (FirebaseConfig.isConfigured(this)) {
            tvFirebaseStatus.setText("Firebase Hazır");
            tvFirebaseStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_green));
        } else {
            tvFirebaseStatus.setText("Firebase Adresi Girin!");
            tvFirebaseStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_orange));
        }
    }

    private void showFirebaseUrlDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(FirebaseConfig.getBaseUrl(this));
        input.setHint("https://proje-default-rtdb.europe-west1.firebasedatabase.app");
        input.setPadding(dp(16), dp(12), dp(16), dp(12));

        new AlertDialog.Builder(this)
                .setTitle("Firebase Realtime Database Adresi")
                .setMessage("Firebase konsolundaki Realtime Database URL'sini yapıştırın:")
                .setView(input)
                .setPositiveButton("Kaydet", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String url = input.getText().toString().trim();
                        if (!url.startsWith("https://")) {
                            Toast.makeText(MainActivity.this, "Adres https:// ile başlamalı!", Toast.LENGTH_LONG).show();
                            return;
                        }
                        FirebaseConfig.setBaseUrl(MainActivity.this, url);
                        firebase.updateBaseUrl(url);
                        refreshFirebaseStatusBadge();
                        tvHomeStatus.setText("Firebase adresi kaydedildi!");
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private boolean validatePreJoin() {
        if (!FirebaseConfig.isConfigured(this)) {
            tvHomeStatus.setText("Önce sağ üstteki 'Ayarlar'dan Firebase adresini girin!");
            showFirebaseUrlDialog();
            return false;
        }
        String name = etPlayerName.getText().toString().trim();
        if (name.isEmpty()) {
            tvHomeStatus.setText("Lütfen önce adını yaz!");
            return false;
        }
        FirebaseConfig.saveName(this, name);
        return true;
    }

    private Player buildSelfPlayer() {
        Player p = new Player();
        p.id = myPlayerId;
        p.name = etPlayerName.getText().toString().trim();
        p.avatar = GameModels.AVATARS[selectedAvatarIndex];
        p.joinedAt = System.currentTimeMillis();
        return p;
    }

    private void createRoom() {
        if (!validatePreJoin()) return;

        final String code = String.format(Locale.US, "%04d", 1000 + new Random().nextInt(9000));
        tvHomeStatus.setText("Oda kuruluyor (" + code + ")...");

        try {
            RoomState lobbyState = GameEngine.createLobby(myPlayerId);
            Player hostPlayer = buildSelfPlayer();

            JSONObject roomRoot = new JSONObject();
            roomRoot.put("state", lobbyState.toJson());
            JSONObject lobbyPlayers = new JSONObject();
            lobbyPlayers.put(myPlayerId, hostPlayer.toJson());
            roomRoot.put("lobbyPlayers", lobbyPlayers);

            firebase.put("rooms/" + code, roomRoot.toString(), new FirebaseClient.SimpleCallback() {
                @Override
                public void onSuccess() {
                    currentRoomCode = code;
                    isHost = true;
                    lastSoundStep = -1;
                    lastSentDecisionStep = -1;
                    tvHomeStatus.setText("");
                    showPanel("LOBBY");
                    startPolling();
                }

                @Override
                public void onError(String message) {
                    tvHomeStatus.setText("Oda kurulamadı: " + message);
                }
            });
        } catch (Exception e) {
            tvHomeStatus.setText("Hata: " + e.getMessage());
        }
    }

    private void joinRoom() {
        if (!validatePreJoin()) return;

        final String code = etRoomCode.getText().toString().trim();
        if (code.length() != 4) {
            tvHomeStatus.setText("Lütfen 4 haneli oda kodunu gir!");
            return;
        }
        tvHomeStatus.setText("Oda aranıyor (" + code + ")...");

        firebase.get("rooms/" + code + "/state", new FirebaseClient.DataCallback() {
            @Override
            public void onSuccess(String jsonBody) {
                if (jsonBody == null || "null".equals(jsonBody.trim())) {
                    tvHomeStatus.setText("Bu kodla bir oda bulunamadı! (" + code + ")");
                    return;
                }
                try {
                    RoomState existingState = RoomState.fromJson(new JSONObject(jsonBody));
                    final boolean alreadyInGame = existingState.players.containsKey(myPlayerId);
                    final boolean inLobby = "LOBBY".equals(existingState.phase);

                    if (!inLobby && !alreadyInGame) {
                        tvHomeStatus.setText("Bu odada oyun zaten başlamış!");
                        return;
                    }

                    final boolean amHost = myPlayerId.equals(existingState.hostId);
                    if (alreadyInGame) {
                        enterRoom(code, amHost);
                        return;
                    }

                    Player me = buildSelfPlayer();
                    firebase.put("rooms/" + code + "/lobbyPlayers/" + myPlayerId, me.toJson().toString(),
                            new FirebaseClient.SimpleCallback() {
                                @Override
                                public void onSuccess() {
                                    enterRoom(code, amHost);
                                }

                                @Override
                                public void onError(String message) {
                                    tvHomeStatus.setText("Odaya katılınamadı: " + message);
                                }
                            });
                } catch (Exception e) {
                    tvHomeStatus.setText("Oda verisi okunamadı: " + e.getMessage());
                }
            }

            @Override
            public void onError(String message) {
                tvHomeStatus.setText("Bağlantı hatası: " + message);
            }
        });
    }

    private void enterRoom(String code, boolean asHost) {
        currentRoomCode = code;
        isHost = asHost;
        lastSoundStep = -1;
        lastSentDecisionStep = -1;
        tvHomeStatus.setText("");
        showPanel("LOBBY");
        startPolling();
    }

    private void startPolling() {
        pollingActive = true;
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.post(pollRunnable);
    }

    private void stopPolling() {
        pollingActive = false;
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void fetchRoomSnapshot() {
        if (pollInFlight || currentRoomCode == null) return;
        pollInFlight = true;
        firebase.get("rooms/" + currentRoomCode, new FirebaseClient.DataCallback() {
            @Override
            public void onSuccess(String jsonBody) {
                pollInFlight = false;
                if (!pollingActive) return;
                if (jsonBody == null || "null".equals(jsonBody.trim())) {
                    return;
                }
                try {
                    RoomSnapshot snap = RoomSnapshot.fromJson(new JSONObject(jsonBody));
                    if (snap.state == null) return;
                    latestSnapshot = snap;
                    isHost = myPlayerId.equals(snap.state.hostId);

                    if (isHost) {
                        processHostRules(snap);
                    }
                    renderSnapshot(snap);
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onError(String message) {
                pollInFlight = false;
            }
        });
    }

    // ==================== HOST OTOMATIK OYUN YONETIMI ====================

    private void processHostRules(RoomSnapshot snap) {
        if (hostWriteInFlight) return;
        RoomState s = snap.state;

        if ("WAIT_DRAW".equals(s.phase)) {
            PlayerAction leaderAction = snap.actions.get(s.torchLeaderId);
            if (leaderAction != null && leaderAction.step == s.step && "DRAW_CARD".equals(leaderAction.type)) {
                GameEngine.drawNextCard(s);
                pushHostState(s);
            }
        } else if ("DECISION".equals(s.phase)) {
            if (GameEngine.allDecisionsReady(s, snap.actions)) {
                GameEngine.resolveDecisions(s, snap.actions, false);
                pushHostState(s);
            }
        } else if ("REVEAL".equals(s.phase)) {
            if (System.currentTimeMillis() >= s.revealUntil) {
                GameEngine.finishReveal(s);
                pushHostState(s);
            }
        }
    }

    private void pushHostState(RoomState state) {
        if (currentRoomCode == null) return;
        hostWriteInFlight = true;
        try {
            firebase.put("rooms/" + currentRoomCode + "/state", state.toJson().toString(),
                    new FirebaseClient.SimpleCallback() {
                        @Override
                        public void onSuccess() {
                            hostWriteInFlight = false;
                        }

                        @Override
                        public void onError(String message) {
                            hostWriteInFlight = false;
                        }
                    });
        } catch (Exception e) {
            hostWriteInFlight = false;
        }
    }

    private void hostStartGame() {
        if (!isHost || latestSnapshot == null) return;
        Map<String, Player> source = !latestSnapshot.lobbyPlayers.isEmpty()
                ? latestSnapshot.lobbyPlayers
                : latestSnapshot.state.players;
        if (source.size() < 2) {
            Toast.makeText(this, "Başlamak için en az 2 madenci gerekli!", Toast.LENGTH_SHORT).show();
            return;
        }
        RoomState s = latestSnapshot.state;
        GameEngine.startNewGame(s, source);
        firebase.delete("rooms/" + currentRoomCode + "/actions", null);
        pushHostState(s);
    }

    private void hostAdvanceNextRound() {
        if (!isHost || latestSnapshot == null || hostWriteInFlight) return;
        RoomState s = latestSnapshot.state;
        if (!"ROUND_END".equals(s.phase)) return;
        GameEngine.startNextRound(s);
        pushHostState(s);
    }

    private void hostForceAdvance() {
        if (!isHost || latestSnapshot == null || hostWriteInFlight) return;
        RoomState s = latestSnapshot.state;
        if ("WAIT_DRAW".equals(s.phase)) {
            GameEngine.drawNextCard(s);
            pushHostState(s);
        } else if ("DECISION".equals(s.phase)) {
            GameEngine.resolveDecisions(s, latestSnapshot.actions, true);
            pushHostState(s);
        } else if ("REVEAL".equals(s.phase)) {
            GameEngine.finishReveal(s);
            pushHostState(s);
        } else if ("ROUND_END".equals(s.phase)) {
            GameEngine.startNextRound(s);
            pushHostState(s);
        }
    }

    // ==================== OYUNCU AKSIYONLARI ====================

    private void sendDrawCardAction() {
        if (latestSnapshot == null || currentRoomCode == null) return;
        RoomState s = latestSnapshot.state;
        if (!"WAIT_DRAW".equals(s.phase) || !myPlayerId.equals(s.torchLeaderId)) return;

        btnDrawCard.setEnabled(false);
        PlayerAction act = new PlayerAction();
        act.step = s.step;
        act.type = "DRAW_CARD";
        act.choice = "";
        try {
            firebase.put("rooms/" + currentRoomCode + "/actions/" + myPlayerId, act.toJson().toString(), null);
        } catch (Exception ignored) {
        }
    }

    private void sendDecisionAction(String choice) {
        if (latestSnapshot == null || currentRoomCode == null) return;
        RoomState s = latestSnapshot.state;
        if (!"DECISION".equals(s.phase)) return;

        lastSentDecisionStep = s.step;
        lastSentChoice = choice;
        layoutDecisionButtons.setVisibility(View.GONE);
        tvActionHint.setVisibility(View.VISIBLE);
        tvActionHint.setText("RETURN".equals(choice)
                ? "\u26FA Kampa dönme kararın gönderildi! Diğerleri bekleniyor..."
                : "\uD83D\uDD26 Devam etme kararın gönderildi! Diğerleri bekleniyor...");

        PlayerAction act = new PlayerAction();
        act.step = s.step;
        act.type = "DECISION";
        act.choice = choice;
        try {
            firebase.put("rooms/" + currentRoomCode + "/actions/" + myPlayerId, act.toJson().toString(), null);
        } catch (Exception ignored) {
        }
    }

    private void sendReaction(String emoji, String text) {
        if (latestSnapshot == null || currentRoomCode == null) return;
        sounds.playClick();
        Player me = latestSnapshot.state.players.get(myPlayerId);
        Reaction r = new Reaction();
        r.ts = System.currentTimeMillis();
        r.senderId = myPlayerId;
        r.senderName = me != null ? me.name : etPlayerName.getText().toString().trim();
        r.senderAvatar = me != null ? me.avatar : GameModels.AVATARS[selectedAvatarIndex];
        r.emoji = emoji;
        r.text = text;
        try {
            firebase.put("rooms/" + currentRoomCode + "/reaction", r.toJson().toString(), null);
        } catch (Exception ignored) {
        }
    }

    // ==================== ARAYUZ GUNCELLEME ====================

    private void renderSnapshot(RoomSnapshot snap) {
        RoomState s = snap.state;
        triggerSoundsForState(s);

        if ("LOBBY".equals(s.phase)) {
            showPanel("LOBBY");
            renderLobby(snap);
        } else if ("GAME_OVER".equals(s.phase)) {
            showPanel("GAME_OVER");
            renderGameOver(s);
        } else {
            showPanel("GAME");
            renderGame(snap);
        }
    }

    private void triggerSoundsForState(RoomState s) {
        if (s.step == lastSoundStep) return;
        lastSoundStep = s.step;

        if ("GAME_OVER".equals(s.phase)) {
            sounds.playVictory();
            particleOverlay.burstConfetti();
        } else if ("ROUND_END".equals(s.phase) && s.collapsed) {
            sounds.playCollapse();
            particleOverlay.burstCollapse();
            animateCardShake();
        } else if ("DECISION".equals(s.phase) && s.lastCard != null) {
            if ("GEM".equals(s.lastCard.type)) {
                sounds.playGem();
                animateCardPop();
                int inCount = Math.max(1, s.getInCavePlayers().size());
                int share = GameEngine.calculateCleanShare(s.lastCard.value, inCount);
                particleOverlay.burstGems("+" + share + " \uD83D\uDC8E");
            } else if ("CHEST".equals(s.lastCard.type)) {
                sounds.playChest();
                animateCardPop();
                particleOverlay.burstGems("\uD83D\uDC51 " + s.lastCard.value);
            } else if ("TRAP".equals(s.lastCard.type)) {
                sounds.playTrapWarning();
                animateCardShake();
            }
        } else if ("REVEAL".equals(s.phase)) {
            animateCardPop();
            particleOverlay.burstGems(null);
        }
    }

    private void animateCardPop() {
        cardStage.setScaleX(0.76f);
        cardStage.setScaleY(0.76f);
        ObjectAnimator sx = ObjectAnimator.ofFloat(cardStage, "scaleX", 0.76f, 1.0f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(cardStage, "scaleY", 0.76f, 1.0f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy);
        set.setDuration(380);
        set.setInterpolator(new OvershootInterpolator(1.6f));
        set.start();
    }

    private void animateCardShake() {
        ObjectAnimator shake = ObjectAnimator.ofFloat(
                cardStage, "translationX", 0f, -20f, 20f, -15f, 15f, -8f, 8f, 0f);
        shake.setDuration(440);
        shake.start();
    }

    private void startTorchPulse() {
        if (torchPulseAnim != null && torchPulseAnim.isRunning()) return;
        ObjectAnimator sx = ObjectAnimator.ofFloat(btnDrawCard, "scaleX", 1.0f, 1.04f, 1.0f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(btnDrawCard, "scaleY", 1.0f, 1.06f, 1.0f);
        sx.setRepeatCount(ValueAnimator.INFINITE);
        sy.setRepeatCount(ValueAnimator.INFINITE);
        torchPulseAnim = new AnimatorSet();
        torchPulseAnim.playTogether(sx, sy);
        torchPulseAnim.setDuration(900);
        torchPulseAnim.start();
    }

    private void stopTorchPulse() {
        if (torchPulseAnim != null) {
            torchPulseAnim.cancel();
            torchPulseAnim = null;
        }
        btnDrawCard.setScaleX(1f);
        btnDrawCard.setScaleY(1f);
    }

    private void renderLobby(RoomSnapshot snap) {
        tvLobbyCode.setText("ODA KODU: " + currentRoomCode);
        int count = snap.lobbyPlayers.size();
        tvLobbyCount.setText(count + " Madenci Bağlı");

        layoutLobbyPlayers.removeAllViews();
        int idx = 1;
        for (Player p : snap.lobbyPlayers.values()) {
            TextView tv = new TextView(this);
            String hostTag = p.id.equals(snap.state.hostId) ? "  (Oda Kurucu)" : "";
            tv.setText(idx + ".  " + p.avatar + "  " + p.name + hostTag);
            tv.setTextSize(22f);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tv.setBackgroundResource(R.drawable.bg_pill);
            tv.setPadding(dp(16), dp(12), dp(16), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(8));
            tv.setLayoutParams(lp);
            layoutLobbyPlayers.addView(tv);
            idx++;
        }

        if (isHost) {
            btnStartGame.setVisibility(View.VISIBLE);
            tvLobbyWaiting.setVisibility(View.GONE);
            btnStartGame.setText("\uD83D\uDD26 OYUNU BAŞLAT (" + count + " Madenci)");
        } else {
            btnStartGame.setVisibility(View.GONE);
            tvLobbyWaiting.setVisibility(View.VISIBLE);
        }
    }

    private void renderGame(RoomSnapshot snap) {
        RoomState s = snap.state;
        Player me = s.players.get(myPlayerId);

        // Ust bar ve magara arka plan temasi
        int caveIdx = Math.max(0, Math.min(s.round - 1, GameModels.CAVE_NAMES.length - 1));
        rootContainer.setBackgroundColor(CAVE_BG_COLORS[caveIdx]);
        tvCaveTitle.setText(GameModels.CAVE_NAMES[caveIdx] + "  (" + s.round + "/" + GameEngine.TOTAL_ROUNDS + ")");

        StringBuilder floorTxt = new StringBuilder("\uD83D\uDC8E Yer: " + s.floorGems);
        if (!s.floorChests.isEmpty()) {
            int chestSum = 0;
            for (Integer c : s.floorChests) chestSum += c;
            floorTxt.append("  |  \uD83D\uDC51 Sandık: ").append(chestSum);
        }
        tvFloorStats.setText(floorTxt.toString());

        if (s.activeTraps.isEmpty()) {
            tvActiveTraps.setText("Tuzak: Yok");
        } else {
            StringBuilder traps = new StringBuilder("Tuzak: ");
            for (String t : s.activeTraps) {
                traps.append(GameModels.trapEmoji(t)).append(" ");
            }
            tvActiveTraps.setText(traps.toString().trim());
        }
        btnHostForce.setVisibility(isHost ? View.VISIBLE : View.GONE);

        // Tezahurat banneri (son 3.5 sn icinde geldiyse goster + ucan emojiler)
        if (snap.latestReaction != null && snap.latestReaction.ts > lastReactionTs) {
            lastReactionTs = snap.latestReaction.ts;
            lastReactionShownAt = System.currentTimeMillis();
            tvReactionBanner.setText(snap.latestReaction.senderAvatar + " " + snap.latestReaction.senderName
                    + ":  " + snap.latestReaction.emoji + " " + snap.latestReaction.text);
            tvReactionBanner.setVisibility(View.VISIBLE);
            particleOverlay.floatReactionEmoji(snap.latestReaction.emoji);
        } else if (System.currentTimeMillis() - lastReactionShownAt > 3500) {
            tvReactionBanner.setVisibility(View.GONE);
        }

        // Orta Kart Sahnesi (Ozel cizilmis cizgi film karti)
        if (s.collapsed) {
            cardStage.setBackgroundResource(R.drawable.bg_card_danger);
            caveCardView.setCardVisual(CaveCardView.MODE_COLLAPSE, "\uD83D\uDCA3", "");
        } else if ("WAIT_DRAW".equals(s.phase)) {
            cardStage.setBackgroundResource(R.drawable.bg_card_dark);
            caveCardView.setCardVisual(CaveCardView.MODE_TORCH, "\uD83D\uDD26", "");
        } else if ("REVEAL".equals(s.phase) || ("ROUND_END".equals(s.phase) && !s.collapsed)) {
            cardStage.setBackgroundResource(R.drawable.bg_card_gold);
            caveCardView.setCardVisual(CaveCardView.MODE_CAMP, "\u26FA", "");
        } else if (s.lastCard != null) {
            if ("TRAP".equals(s.lastCard.type)) {
                cardStage.setBackgroundResource(R.drawable.bg_card_danger);
                caveCardView.setCardVisual(CaveCardView.MODE_TRAP, s.lastCard.emoji, "");
            } else if ("CHEST".equals(s.lastCard.type)) {
                cardStage.setBackgroundResource(R.drawable.bg_card_gold);
                caveCardView.setCardVisual(CaveCardView.MODE_CHEST, s.lastCard.emoji, s.lastCard.value + " \uD83D\uDC8E");
            } else {
                cardStage.setBackgroundResource(R.drawable.bg_card_dark);
                caveCardView.setCardVisual(CaveCardView.MODE_GEM, s.lastCard.emoji, "+" + s.lastCard.value);
            }
        }
        tvHeadline.setText(s.headline);
        tvSubline.setText(s.subline);

        // Acilan kartlar seridi
        if (s.openedCards.isEmpty()) {
            tvHistoryStrip.setText("Mağara yolu: Henüz kart açılmadı");
        } else {
            StringBuilder hist = new StringBuilder("Mağara yolu: ");
            for (int i = 0; i < s.openedCards.size(); i++) {
                Card c = s.openedCards.get(i);
                if (i > 0) hist.append("  >  ");
                if ("GEM".equals(c.type)) hist.append(c.emoji).append(c.value);
                else if ("CHEST".equals(c.type)) hist.append(c.emoji).append(c.value);
                else hist.append(c.emoji);
            }
            tvHistoryStrip.setText(hist.toString());
        }

        // Alt Aksiyon Alani
        btnDrawCard.setVisibility(View.GONE);
        layoutDecisionButtons.setVisibility(View.GONE);
        layoutCheerPanel.setVisibility(View.GONE);
        btnNextRound.setVisibility(View.GONE);
        tvActionHint.setVisibility(View.GONE);

        boolean amInCave = (me != null && me.inCave);

        if ("WAIT_DRAW".equals(s.phase)) {
            if (myPlayerId.equals(s.torchLeaderId)) {
                btnDrawCard.setVisibility(View.VISIBLE);
                btnDrawCard.setEnabled(true);
                startTorchPulse();
            } else {
                stopTorchPulse();
                if (!amInCave) {
                    layoutCheerPanel.setVisibility(View.VISIBLE);
                } else {
                    Player leader = s.players.get(s.torchLeaderId);
                    String name = leader != null ? (leader.avatar + " " + leader.name) : "Lider";
                    tvActionHint.setVisibility(View.VISIBLE);
                    tvActionHint.setText("\uD83D\uDD26 Meşale sırası " + name + " oyuncusunda...");
                }
            }
        } else {
            stopTorchPulse();
        }
        if ("DECISION".equals(s.phase)) {
            if (!amInCave) {
                layoutCheerPanel.setVisibility(View.VISIBLE);
            } else {
                PlayerAction myAct = snap.actions.get(myPlayerId);
                boolean alreadyDecided = (lastSentDecisionStep == s.step)
                        || (myAct != null && myAct.step == s.step && "DECISION".equals(myAct.type));

                if (!alreadyDecided) {
                    layoutDecisionButtons.setVisibility(View.VISIBLE);
                } else {
                    int decidedCount = countDecidedPlayers(s, snap.actions);
                    int totalInCave = s.getInCavePlayers().size();
                    tvActionHint.setVisibility(View.VISIBLE);
                    String pickTxt = "RETURN".equals(lastSentChoice) ? "Kampa Dön" : "Devam Et";
                    tvActionHint.setText("Kararın (" + pickTxt + ") alındı! Bekleniyor: "
                            + decidedCount + " / " + totalInCave);
                }
            }
        } else if ("REVEAL".equals(s.phase)) {
            tvActionHint.setVisibility(View.VISIBLE);
            tvActionHint.setText("Sonraki adıma geçiliyor...");
        } else if ("ROUND_END".equals(s.phase)) {
            if (isHost) {
                btnNextRound.setVisibility(View.VISIBLE);
                btnNextRound.setText(s.round >= GameEngine.TOTAL_ROUNDS
                        ? "\uD83C\uDFC6 ŞAMPİYONLAR PODYUMUNU GÖSTER"
                        : "SONRAKİ MAĞARAYA GEÇ (" + (s.round + 1) + "/" + GameEngine.TOTAL_ROUNDS + ")");
            } else {
                tvActionHint.setVisibility(View.VISIBLE);
                tvActionHint.setText("Oda kurucu sonraki mağarayı başlatıyor...");
            }
        }

        // Sag Panel: Benim Kasam + Oyuncular
        if (me != null) {
            tvMyVaultBanner.setText("KASAN: " + me.bankGems + " \uD83D\uDC8E   |   ÇANTAN: " + me.bagGems + " \uD83D\uDC8E");
        }

        layoutPlayersList.removeAllViews();
        for (Player p : s.getOrderedPlayers()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            boolean isLeader = p.id.equals(s.torchLeaderId) && p.inCave;
            row.setBackgroundResource(isLeader ? R.drawable.bg_card_gold : R.drawable.bg_pill);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(6));
            row.setLayoutParams(rlp);

            TextView tvLeft = new TextView(this);
            String torch = isLeader ? " \uD83D\uDD26" : "";
            String decidedMark = "";
            if ("DECISION".equals(s.phase) && p.inCave) {
                PlayerAction pa = snap.actions.get(p.id);
                if (pa != null && pa.step == s.step && "DECISION".equals(pa.type)) {
                    decidedMark = "  [Hazır]";
                }
            }
            tvLeft.setText(p.avatar + " " + p.name + torch + decidedMark);
            tvLeft.setTextSize(16f);
            tvLeft.setTextColor(ContextCompat.getColor(this,
                    p.inCave ? R.color.text_primary : R.color.text_secondary));
            tvLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvRight = new TextView(this);
            if (p.inCave) {
                tvRight.setText("Çanta: " + p.bagGems + " | Kasa: " + p.bankGems + " \uD83D\uDC8E");
                tvRight.setTextColor(ContextCompat.getColor(this, R.color.accent_gem));
            } else {
                tvRight.setText("\u26FA Kasa: " + p.bankGems + " \uD83D\uDC8E");
                tvRight.setTextColor(ContextCompat.getColor(this, R.color.accent_gold));
            }
            tvRight.setTextSize(14f);

            row.addView(tvLeft);
            row.addView(tvRight);
            layoutPlayersList.addView(row);
        }
    }

    private void renderGameOver(RoomState s) {
        List<Player> ranked = GameEngine.getLeaderboard(s);
        layoutPodiumList.removeAllViews();

        for (int i = 0; i < ranked.size(); i++) {
            Player p = ranked.get(i);
            String rankIcon;
            if (i == 0) rankIcon = "\uD83C\uDFC6 1.";
            else if (i == 1) rankIcon = "\u2B50 2.";
            else if (i == 2) rankIcon = "\uD83C\uDF1F 3.";
            else rankIcon = (i + 1) + ".";

            String badge = GameEngine.getFunBadgeForPlayer(p, ranked);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(i == 0 ? R.drawable.bg_card_gold : R.drawable.bg_pill);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            row.setLayoutParams(lp);

            TextView tvName = new TextView(this);
            tvName.setText(rankIcon + "  " + p.avatar + " " + p.name + "    (" + badge + ")");
            tvName.setTextSize(20f);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvScore = new TextView(this);
            tvScore.setText(p.bankGems + " \uD83D\uDC8E");
            tvScore.setTextSize(24f);
            tvScore.setTextColor(ContextCompat.getColor(this, R.color.accent_gold));

            row.addView(tvName);
            row.addView(tvScore);
            layoutPodiumList.addView(row);
        }

        btnPlayAgain.setVisibility(isHost ? View.VISIBLE : View.GONE);
    }

    private int countDecidedPlayers(RoomState s, Map<String, PlayerAction> actions) {
        int c = 0;
        for (Player p : s.getInCavePlayers()) {
            PlayerAction a = actions.get(p.id);
            if (a != null && a.step == s.step && "DECISION".equals(a.type)) {
                c++;
            }
        }
        return c;
    }

    private void confirmLeaveGame() {
        new AlertDialog.Builder(this)
                .setTitle("Odadan Çık")
                .setMessage("Ana menüye dönmek istiyor musun?")
                .setPositiveButton("Evet, Çık", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        leaveRoomToHome();
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void leaveRoomToHome() {
        stopPolling();
        currentRoomCode = null;
        isHost = false;
        latestSnapshot = null;
        showPanel("HOME");
    }

    private void showPanel(String name) {
        if (!"GAME".equals(name)) {
            rootContainer.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_deep));
            stopTorchPulse();
        }
        panelHome.setVisibility("HOME".equals(name) ? View.VISIBLE : View.GONE);
        panelLobby.setVisibility("LOBBY".equals(name) ? View.VISIBLE : View.GONE);
        panelGame.setVisibility("GAME".equals(name) ? View.VISIBLE : View.GONE);
        panelGameOver.setVisibility("GAME_OVER".equals(name) ? View.VISIBLE : View.GONE);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPolling();
        if (firebase != null) firebase.shutdown();
        if (sounds != null) sounds.shutdown();
    }
}
