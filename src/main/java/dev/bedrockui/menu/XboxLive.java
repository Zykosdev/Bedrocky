package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class XboxLive {
   static volatile XboxLive.State state = XboxLive.State.SIGNED_OUT;
   static volatile String error = "";
   static volatile String userCode = "";
   static volatile String verifyUri = "https://www.microsoft.com/link";
   static volatile String myXuid = "";
   static volatile String myGamertag = "";
   static volatile String myPic = "";
   static volatile List<XboxLive.Person> friends = List.of();
   static volatile List<XboxLive.Person> results = null;
   static volatile List<XboxLive.Person> recommended = null;
   static volatile List<XboxLive.Person> recent = null;
   static volatile List<XboxLive.Person> followers = null;
   static volatile int resultCount;
   static volatile boolean loadingFriends;
   static volatile boolean searching;
   static volatile boolean loadingPeople;
   static volatile long friendsAt;
   private static final boolean LEGACY = XboxLive.class.getResource("/assets/orevista/xbox_legacy.txt") != null;
   private static final String DEFAULT_CLIENT = legacyClient();
   private static final String SCOPE = "service::user.auth.xboxlive.com::MBI_SSL";
   private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15L)).followRedirects(Redirect.NORMAL).build();
   private static final ExecutorService worker = Executors.newSingleThreadExecutor(var0 -> {
      Thread thread = new Thread(var0, "ANS Xbox Live");
      thread.setDaemon(true);
      return thread;
   });
   private static String clientId = DEFAULT_CLIENT;
   private static String refresh = "";
   private static String auth = "";
   private static long authUntil;
   private static boolean loaded;
   private static volatile boolean cancel;
   private static final String OWN = ownClient();
   private static final String MS = "https://login.microsoftonline.com/consumers/oauth2/v2.0/";
   private static final String OWN_SCOPE = "XboxLive.signin offline_access";
   private static volatile long lastTry;
   private static String pendingAccess;
   private static final Map<String, XboxLive.ProfileData> profiles = new ConcurrentHashMap<>();
   private static volatile String mcTitle;
   static final Set<String> muted = ConcurrentHashMap.newKeySet();
   private static final Path MUTED = Path.of("config", "orevista_muted.txt");
   static volatile String friendError;
   private static final Map<String, Long> pending;

   private XboxLive() {}

   private static String legacyClient() {
        try { return (String) ZBuild.priv("ZNative", "xboxClient", new Class<?>[0]); } catch (Throwable t) { return LEGACY ? "00000000441cc96b" : ""; }
    }

   private static String ownClient() {
        try (java.io.InputStream in = XboxLive.class.getResourceAsStream("/assets/orevista/xbox_client.txt")) {
            if (in == null) return null;
            String s = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
            return s.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") ? s : null;
        } catch (Throwable t) { return null; }
    }

   /** Can this build sign in to Xbox? The private one always; the public one only with its own Microsoft app. */
    static boolean enabled() { return !ZBuild.PUBLIC || OWN != null || LEGACY; }

   /** Signing in with Bedrocky's own Microsoft app (Microsoft identity platform v2). */
    private static boolean official() { return ZBuild.PUBLIC && OWN != null; }

   private static Path file() {
        if (official()) return Path.of("config", "orevista", "xbox_session.json");   // the public build's own file
        Path p = Path.of("config", "orevista_xbox.json"), old = Path.of("config", "bedrockui_xbox.json");
        try { if (!Files.exists(p) && Files.exists(old)) Files.move(old, p); } catch (Throwable ignored) {}   // keep the sign-in from older builds
        return p;
    }

   private static void load() {
        if (loaded) return;
        loaded = true;
        if (!enabled()) return;   // public build without its own Microsoft app: never reads or keeps a sign-in
        if (official()) clientId = OWN;   // the public build always signs in as itself (Bedrocky's own Microsoft app)
        try {
            if (!Files.exists(file())) return;
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            if (!official() && o.has("clientId") && !o.get("clientId").getAsString().isBlank()) clientId = o.get("clientId").getAsString();
            if (o.has("refreshToken")) refresh = o.get("refreshToken").getAsString();
            if (o.has("gamertag")) myGamertag = o.get("gamertag").getAsString();
        } catch (Throwable t) { System.out.println("[Orevista/Xbox] config " + t); }
    }

   private static void save() {
      try {
         Files.createDirectories(file().getParent());
         JsonObject jsonobject = new JsonObject();
         if (!official() && !DEFAULT_CLIENT.equals(clientId)) {
            jsonobject.addProperty("clientId", clientId);
         }

         jsonobject.addProperty("refreshToken", refresh);
         jsonobject.addProperty("gamertag", myGamertag);
         Files.writeString(file(), jsonobject.toString());
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Xbox] save " + throwable);
      }
   }

   /** Called whenever the drawer opens: resume a saved session or stay signed out. */
    static void wake() {
        if (!enabled()) return;   // public build without its own Microsoft app: no Xbox sign-in
        load();
        if (state == State.ERROR && !refresh.isEmpty() && System.currentTimeMillis() - lastTry > 30_000) state = State.SIGNED_OUT;   // retry a lost connection
        if (state == State.SIGNED_OUT && !refresh.isEmpty()) {
            lastTry = System.currentTimeMillis();
            state = State.SIGNING_IN;
            worker.execute(() -> { try { refreshTokens(); signInXbox(); state = State.READY; fetchFriends(); } catch (Throwable t) { fail(t); } });
        } else if (state == State.READY && System.currentTimeMillis() - friendsAt > 30_000) refreshFriends();
    }

   static boolean hasSession() { load(); return !refresh.isEmpty(); }

   private static void fail(Throwable t) {
        System.out.println("[Orevista/Xbox] " + t);
        error = t.getMessage() == null ? t.toString() : t.getMessage();
        state = State.ERROR;
    }

   // ---------------- device code sign-in ----------------

    static void startSignIn() {
        if (!enabled()) { state = State.SIGNED_OUT; return; }   // public build without its own Microsoft app
        load();
        cancel = false;
        state = State.STARTING;
        worker.execute(() -> {
            try {
                JsonObject dc = official()
                    ? form(MS + "devicecode", "client_id=" + enc(clientId) + "&scope=" + enc(OWN_SCOPE))
                    : form("https://login.live.com/oauth20_connect.srf",
                        "client_id=" + enc(clientId) + "&scope=" + enc(SCOPE) + "&response_type=device_code");
                userCode = dc.get("user_code").getAsString();
                verifyUri = dc.has("verification_uri") ? dc.get("verification_uri").getAsString() : "https://www.microsoft.com/link";
                String device = dc.get("device_code").getAsString();
                int interval = dc.has("interval") ? Math.max(1, dc.get("interval").getAsInt()) : 5;
                long until = System.currentTimeMillis() + (dc.has("expires_in") ? dc.get("expires_in").getAsLong() : 900) * 1000L;
                state = State.WAITING_CODE;
                while (!cancel && System.currentTimeMillis() < until) {
                    Thread.sleep(interval * 1000L);
                    HttpResponse<String> r = post(official() ? MS + "token" : "https://login.live.com/oauth20_token.srf",
                        "client_id=" + enc(clientId) + "&device_code=" + enc(device) + "&grant_type=" + enc("urn:ietf:params:oauth:grant-type:device_code"));
                    JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                    if (o.has("access_token")) {
                        state = State.SIGNING_IN;
                        refresh = o.get("refresh_token").getAsString();
                        userToken(o.get("access_token").getAsString());
                        save();
                        state = State.READY;
                        fetchFriends();
                        return;
                    }
                    String err = o.has("error") ? o.get("error").getAsString() : "";
                    if (err.equals("slow_down")) interval += 5;
                    else if (!err.equals("authorization_pending")) throw new RuntimeException(o.has("error_description") ? o.get("error_description").getAsString() : err);
                }
                if (!cancel) throw new RuntimeException(L.t("The code expired. Please try again."));
                state = State.SIGNED_OUT;
            } catch (Throwable t) { fail(t); }
        });
    }

   static void cancelSignIn() { cancel = true; state = refresh.isEmpty() ? State.SIGNED_OUT : State.READY; }

   static void signOut() {
        cancel = true;
        refresh = ""; auth = ""; authUntil = 0; myGamertag = ""; myXuid = ""; myPic = "";
        friends = List.of(); results = null;
        save();
        state = State.SIGNED_OUT;
    }

   private static void refreshTokens() throws Exception {
        HttpResponse<String> r = official()
            ? post(MS + "token", "client_id=" + enc(clientId) + "&scope=" + enc(OWN_SCOPE) + "&grant_type=refresh_token&refresh_token=" + enc(refresh))
            : post("https://login.live.com/oauth20_token.srf",
                "client_id=" + enc(clientId) + "&scope=" + enc(SCOPE) + "&grant_type=refresh_token&refresh_token=" + enc(refresh));
        JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
        if (!o.has("access_token")) { refresh = ""; save(); throw new RuntimeException(L.t("Your Xbox session expired. Please sign in again.")); }
        if (o.has("refresh_token")) { refresh = o.get("refresh_token").getAsString(); save(); }
        pendingAccess = o.get("access_token").getAsString();
    }

   private static void signInXbox() throws Exception { userToken(pendingAccess); pendingAccess = null; save(); }

   private static void userToken(String access) throws Exception {
        JsonObject props = new JsonObject();
        props.addProperty("AuthMethod", "RPS");
        props.addProperty("SiteName", "user.auth.xboxlive.com");
        props.addProperty("RpsTicket", (official() ? "d=" : "t=") + access);   // v2 (own app) tokens go with "d="
        JsonObject body = new JsonObject();
        body.add("Properties", props);
        body.addProperty("RelyingParty", "http://auth.xboxlive.com");
        body.addProperty("TokenType", "JWT");
        JsonObject u = json("https://user.auth.xboxlive.com/user/authenticate", body);
        String ut = u.get("Token").getAsString();

        JsonObject xp = new JsonObject();
        xp.addProperty("SandboxId", "RETAIL");
        JsonArray arr = new JsonArray(); arr.add(ut);
        xp.add("UserTokens", arr);
        JsonObject xb = new JsonObject();
        xb.add("Properties", xp);
        xb.addProperty("RelyingParty", "http://xboxlive.com");
        xb.addProperty("TokenType", "JWT");
        JsonObject x = json("https://xsts.auth.xboxlive.com/xsts/authorize", xb);
        JsonObject xui = x.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject();
        auth = "XBL3.0 x=" + xui.get("uhs").getAsString() + ";" + x.get("Token").getAsString();
        authUntil = System.currentTimeMillis() + 12 * 3600_000L;
        if (xui.has("xid")) myXuid = xui.get("xid").getAsString();
        if (xui.has("gtg")) myGamertag = xui.get("gtg").getAsString();
        try {
            JsonObject p = get("https://profile.xboxlive.com/users/me/profile/settings?settings=Gamertag,ModernGamertag,UniqueModernGamertag,GameDisplayPicRaw", "2");
            JsonObject user = p.getAsJsonArray("profileUsers").get(0).getAsJsonObject();
            if (myXuid.isEmpty()) myXuid = str(user, "id");
            String uniq = "", modern = "", classic = "";
            for (JsonElement e : user.getAsJsonArray("settings")) {
                JsonObject s = e.getAsJsonObject();
                String id = str(s, "id"), v = str(s, "value");
                if (id.equals("UniqueModernGamertag")) uniq = v.replace("#", "");
                else if (id.equals("ModernGamertag")) modern = v;
                else if (id.equals("Gamertag")) classic = v;
                else if (id.equals("GameDisplayPicRaw")) myPic = v;
            }
            if (!uniq.isEmpty()) myGamertag = uniq; else if (!modern.isEmpty()) myGamertag = modern; else if (!classic.isEmpty()) myGamertag = classic;
        } catch (Throwable t) { System.out.println("[Orevista/Xbox] profile " + t); }
    }

   private static void ensureAuth() throws Exception {
        if (!auth.isEmpty() && System.currentTimeMillis() < authUntil) return;
        refreshTokens();
        signInXbox();
    }

   // ---------------- people ----------------

    static void refreshFriends() {
        if (state != State.READY || loadingFriends) return;
        loadingFriends = true;
        worker.execute(() -> { try { fetchFriends(); } catch (Throwable t) { System.out.println("[Orevista/Xbox] friends " + t); } finally { loadingFriends = false; } });
    }

   private static void fetchFriends() throws Exception {
        ensureAuth();
        JsonObject o = get("https://peoplehub.xboxlive.com/users/me/people/social/decoration/presencedetail", "5");
        List<Person> list = people(o);
        list.removeIf(p -> !p.friend());
        list.sort((a, b) -> a.online != b.online ? (a.online ? -1 : 1) : a.gamertag.compareToIgnoreCase(b.gamertag));
        friends = list;
        friendsAt = System.currentTimeMillis();
    }

   static void search(String q) {
        String query = q.trim();
        if (query.isEmpty()) { results = null; return; }
        searching = true;
        worker.execute(() -> {
            List<Person> out = new ArrayList<>();
            try {
                ensureAuth();
                try {
                    out.addAll(people(get("https://peoplehub.xboxlive.com/users/me/people/search/decoration/detail,presencedetail?q=" + enc(query) + "&maxItems=50", "5")));
                } catch (Throwable t) { System.out.println("[Orevista/Xbox] search " + t); }
                if (out.isEmpty()) {
                    // exact gamertag lookup as a fallback
                    try {
                        JsonObject p = get("https://profile.xboxlive.com/users/gt(" + enc(query).replace("+", "%20") + ")/profile/settings?settings=Gamertag,ModernGamertag,UniqueModernGamertag,GameDisplayPicRaw", "2");
                        JsonObject u = p.getAsJsonArray("profileUsers").get(0).getAsJsonObject();
                        Person pr = new Person();
                        pr.xuid = str(u, "id");
                        for (JsonElement e : u.getAsJsonArray("settings")) {
                            JsonObject s = e.getAsJsonObject();
                            String id = str(s, "id"), v = str(s, "value");
                            if (id.equals("UniqueModernGamertag") && !v.isEmpty()) pr.gamertag = v.replace("#", "");
                            else if ((id.equals("ModernGamertag") || id.equals("Gamertag")) && !v.isEmpty() && pr.gamertag == null) pr.gamertag = v;
                            else if (id.equals("GameDisplayPicRaw")) pr.pic = v;
                        }
                        for (Person f : friends) if (f.xuid.equals(pr.xuid)) { pr.following = true; pr.followsMe = true; }
                        if (pr.gamertag != null) out.add(pr);
                    } catch (Throwable ignored) {}
                }
                out.removeIf(p -> p.xuid.equals(myXuid));
            } catch (Throwable t) { System.out.println("[Orevista/Xbox] search " + t); }
            resultCount = out.size();
            results = out;
            searching = false;
        });
    }

   /** Recommended friends, Recently played with, Followers (the Find people page). */
    static void loadPeople() {
        if (state != State.READY || loadingPeople) return;
        loadingPeople = true;
        worker.execute(() -> {
            try {
                ensureAuth();
                List<Person> rec = new ArrayList<>(), rp = new ArrayList<>(), fol = new ArrayList<>();
                try { rec = people(get("https://peoplehub.xboxlive.com/users/me/people/recommendations/decoration/detail,presencedetail", "5")); }
                catch (Throwable t) { System.out.println("[Orevista/Xbox] recommendations " + t); }
                try { rp = people(get("https://peoplehub.xboxlive.com/users/me/people/recentplayers/decoration/detail,presencedetail", "5")); }
                catch (Throwable t) { System.out.println("[Orevista/Xbox] recent " + t); }
                try { fol = people(get("https://peoplehub.xboxlive.com/users/me/people/followers/decoration/detail,presencedetail", "5")); }
                catch (Throwable t) { System.out.println("[Orevista/Xbox] followers " + t); }
                rec.removeIf(p -> p.xuid.equals(myXuid));
                rp.removeIf(p -> p.xuid.equals(myXuid));
                fol.removeIf(p -> p.xuid.equals(myXuid));
                recommended = rec; recent = rp; followers = fol;
            } catch (Throwable t) { System.out.println("[Orevista/Xbox] people " + t); }
            finally { loadingPeople = false; }
        });
    }

   /** Silenciar: their messages are hidden; remembered in config/orevista_muted.txt. */
    static void setMuted(String xuid, boolean on) {
        if (on) muted.add(xuid); else muted.remove(xuid);
        try { Files.createDirectories(MUTED.getParent()); Files.write(MUTED, new ArrayList<>(muted)); } catch (Throwable ignored) {}
    }

   static void report(XboxLive.Person var0, String var1, String var2, Consumer<Boolean> var3) {
      worker.execute(
         () -> {
            boolean flag = false;

            try {
               ensureAuth();
               JsonObject jsonobject = new JsonObject();
               jsonobject.add("sessionRef", null);
               jsonobject.addProperty("feedbackType", var1);
               jsonobject.addProperty("textReason", var2.length() > 500 ? var2.substring(0, 500) : var2);
               jsonobject.add("evidenceId", null);
               HttpRequest httprequest = base("https://reputation.xboxlive.com/users/xuid(" + var0.xuid + ")/feedback", "101")
                  .header("Content-Type", "application/json")
                  .POST(BodyPublishers.ofString(jsonobject.toString()))
                  .build();
               HttpResponse httpresponse = http.send(httprequest, BodyHandlers.ofString());
               flag = httpresponse.statusCode() / 100 == 2;
               if (!flag) {
                  System.out.println("[Orevista/Xbox] report HTTP " + httpresponse.statusCode() + " " + (String)httpresponse.body());
               }
            } catch (Throwable throwable) {
               System.out.println("[Orevista/Xbox] report " + throwable);
            }

            var3.accept(flag);
         }
      );
   }

   /** Minecraft (Bedrock) achievements and gamerscore for a player; denied = their privacy hides it. */
    static ProfileData profile(String xuid) {
        ProfileData pd = profiles.get(xuid);
        if (pd != null) return pd;
        ProfileData nd = new ProfileData();
        profiles.put(xuid, nd);
        worker.execute(() -> {
            try {
                ensureAuth();
                if (!xuid.equals(myXuid)) {
                    try {
                        JsonObject b = get("https://privacy.xboxlive.com/users/xuid(" + myXuid + ")/people/never", "4");
                        if (b.has("users")) for (JsonElement e : b.getAsJsonArray("users")) if (str(e.getAsJsonObject(), "xuid").equals(xuid)) nd.blocked = true;
                    } catch (Throwable ignored) {}
                }
                String title = minecraftTitle();
                JsonObject a;
                try { a = get("https://achievements.xboxlive.com/users/xuid(" + xuid + ")/achievements?titleId=" + title + "&maxItems=1000", "2"); }
                catch (Throwable t) { nd.denied = true; nd.loaded = true; return; }
                List<Achievement> all = new ArrayList<>();
                if (a.has("achievements")) for (JsonElement e : a.getAsJsonArray("achievements")) {
                    JsonObject j = e.getAsJsonObject();
                    Achievement ac = new Achievement();
                    ac.name = str(j, "name");
                    String st = str(j, "progressState");
                    ac.done = st.equalsIgnoreCase("Achieved");
                    ac.started = st.equalsIgnoreCase("InProgress");
                    ac.desc = ac.done || str(j, "lockedDescription").isEmpty() ? str(j, "description") : str(j, "lockedDescription");
                    if (j.has("rewards")) for (JsonElement r : j.getAsJsonArray("rewards")) {
                        JsonObject ro = r.getAsJsonObject();
                        if (str(ro, "type").equalsIgnoreCase("Gamerscore")) try { ac.score = Integer.parseInt(str(ro, "value")); } catch (Throwable ignored) {}
                    }
                    if (j.has("mediaAssets")) for (JsonElement m : j.getAsJsonArray("mediaAssets")) {
                        JsonObject mo = m.getAsJsonObject();
                        if (ac.icon.isEmpty() || str(mo, "type").equalsIgnoreCase("Icon")) ac.icon = str(mo, "url");
                    }
                    ac.id = str(j, "id");
                    if (j.has("progression") && j.get("progression").isJsonObject()) {
                        JsonObject pr = j.getAsJsonObject("progression");
                        try { ac.unlocked = java.time.Instant.parse(str(pr, "timeUnlocked")).toEpochMilli(); } catch (Throwable ignored) {}
                        try {
                            JsonObject rq = pr.getAsJsonArray("requirements").get(0).getAsJsonObject();
                            float cur = Float.parseFloat(str(rq, "current")), tgt = Float.parseFloat(str(rq, "target"));
                            ac.current = (long) cur; ac.target = (long) tgt;
                            if (tgt > 0) ac.progress = Math.max(0, Math.min(1, cur / tgt));
                        } catch (Throwable ignored) {}
                    }
                    if (ac.done) ac.progress = 1;
                    all.add(ac);
                }
                int e = 0, se = 0, stt = 0;
                for (Achievement ac : all) { stt += ac.score; if (ac.done) { e++; se += ac.score; } }
                nd.earned = e; nd.total = all.size(); nd.scoreEarned = se; nd.scoreTotal = stt;
                int ip = 0; for (Achievement ac : all) if (ac.started && !ac.done) ip++;
                nd.inProgress = ip;
                nd.all = all;
                // Bedrock suggests achievements you have not started yet
                List<Achievement> next = new ArrayList<>(all);
                next.removeIf(ac -> ac.done || ac.started || ZAchievements.tracked().contains(ac.id));
                nd.next = next.subList(0, Math.min(3, next.size()));
                List<Achievement> rec = new ArrayList<>(all);
                rec.removeIf(ac -> !ac.done);
                rec.sort((x, y) -> Long.compare(y.unlocked, x.unlocked));
                nd.recent = rec.subList(0, Math.min(3, rec.size()));
            } catch (Throwable t) { System.out.println("[Orevista/Xbox] profile " + t); nd.denied = true; }
            nd.loaded = true;
        });
        return nd;
    }

   static void forgetProfile(String xuid) { profiles.remove(xuid); }

   /** Title id of Minecraft (Bedrock) from your title history; 896928775 is Minecraft for Windows. */
    private static String minecraftTitle() {
        if (mcTitle != null) return mcTitle;
        String best = "896928775";
        try {
            JsonObject t = get("https://titlehub.xboxlive.com/users/xuid(" + myXuid + ")/titles/titlehistory/decoration/achievement", "2");
            int bestScore = -1;
            if (t.has("titles")) for (JsonElement e : t.getAsJsonArray("titles")) {
                JsonObject j = e.getAsJsonObject();
                if (!str(j, "name").toLowerCase().startsWith("minecraft")) continue;
                int sc = 0;
                try { sc = j.getAsJsonObject("achievement").get("totalGamerscore").getAsInt(); } catch (Throwable ignored) {}
                if (str(j, "name").equalsIgnoreCase("Minecraft") && sc > bestScore) { bestScore = sc; best = str(j, "titleId"); }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Xbox] titles " + t); }
        mcTitle = best;
        return best;
    }

   /** Full person info (presence, follow state) for one xuid. */
    static void refreshPerson(Person p) {
        worker.execute(() -> {
            try {
                ensureAuth();
                List<Person> l = people(get("https://peoplehub.xboxlive.com/users/me/people/xuids(" + p.xuid + ")/decoration/detail,presencedetail", "5"));
                if (!l.isEmpty()) { Person n = l.get(0); Long t = pending.get(p.xuid); if (t == null || System.currentTimeMillis() - t > 60_000) p.following = n.following; p.followsMe = n.followsMe; p.online = n.online; p.presenceText = n.presenceText; if (p.pic == null || p.pic.isEmpty()) p.pic = n.pic; }
            } catch (Throwable t) { System.out.println("[Orevista/Xbox] person " + t); }
        });
    }

   static void setBlocked(XboxLive.Person var0, boolean var1) {
      worker.execute(
         () -> {
            try {
               ensureAuth();
               JsonObject jsonobject = new JsonObject();
               jsonobject.addProperty("xuid", var0.xuid);
               Builder builder = base("https://privacy.xboxlive.com/users/xuid(" + myXuid + ")/people/never", "4").header("Content-Type", "application/json");
               HttpRequest httprequest = var1
                  ? builder.PUT(BodyPublishers.ofString(jsonobject.toString())).build()
                  : builder.method("DELETE", BodyPublishers.ofString(jsonobject.toString())).build();
               HttpResponse httpresponse = http.send(httprequest, BodyHandlers.ofString());
               XboxLive.ProfileData xboxlive$profiledata = profiles.get(var0.xuid);
               if (httpresponse.statusCode() / 100 == 2 && xboxlive$profiledata != null) {
                  xboxlive$profiledata.blocked = var1;
               }

               if (var1) {
                  var0.following = false;
                  fetchFriends();
               }

               if (httpresponse.statusCode() / 100 != 2) {
                  System.out.println("[Orevista/Xbox] block HTTP " + httpresponse.statusCode());
               }
            } catch (Throwable throwable) {
               System.out.println("[Orevista/Xbox] block " + throwable);
            }
         }
      );
   }

   static int onlineCount() { int n = 0; for (Person p : friends) if (p.online) n++; return n; }

   /** Message for the last add/remove that Xbox refused (shown once as a toast), or null. */
    static String takeFriendError() { String e = friendError; friendError = null; return e; }

   static void setFriend(XboxLive.Person var0, boolean var1) {
      var0.following = var1;
      pending.put(var0.xuid, System.currentTimeMillis());
      worker.execute(
         () -> {
            int i = -1;

            try {
               ensureAuth();
               JsonObject jsonobject = new JsonObject();
               JsonArray jsonarray = new JsonArray();
               jsonarray.add(var0.xuid);
               jsonobject.add("xuids", jsonarray);
               HttpRequest httprequest = base("https://social.xboxlive.com/users/me/people/xuids?method=" + (var1 ? "add" : "remove"), "1")
                  .header("Content-Type", "application/json")
                  .POST(BodyPublishers.ofString(jsonobject.toString()))
                  .build();
               i = http.send(httprequest, BodyHandlers.ofString()).statusCode();
               if (i / 100 != 2) {
                  Builder builder = base("https://social.xboxlive.com/users/xuid(" + myXuid + ")/people/xuid(" + var0.xuid + ")", "2");
                  i = http.send(var1 ? builder.PUT(BodyPublishers.noBody()).build() : builder.DELETE().build(), BodyHandlers.ofString()).statusCode();
               }
            } catch (Throwable throwable1) {
               System.out.println("[Orevista/Xbox] friend " + throwable1);
            }

            if (i / 100 == 2) {
               var0.following = var1;

               try {
                  fetchFriends();
               } catch (Throwable throwable) {
               }
            } else {
               System.out.println("[Orevista/Xbox] friend " + (var1 ? "add" : "remove") + " failed, HTTP " + i);
               var0.following = !var1;
               pending.remove(var0.xuid);
               friendError = var1
                  ? L.t("Xbox didn't accept the request to ") + var0.gamertag + L.t(". Please try again.")
                  : L.t("Couldn't cancel the request.");
            }
         }
      );
   }

   private static List<Person> people(JsonObject o) {
        List<Person> list = new ArrayList<>();
        if (!o.has("people")) return list;
        for (JsonElement e : o.getAsJsonArray("people")) {
            JsonObject j = e.getAsJsonObject();
            Person p = new Person();
            p.xuid = str(j, "xuid");
            String umg = str(j, "uniqueModernGamertag").replace("#", ""), mg = str(j, "modernGamertag");
            p.gamertag = !umg.isEmpty() ? umg : !mg.isEmpty() ? mg : !str(j, "gamertag").isEmpty() ? str(j, "gamertag") : str(j, "displayName");
            p.pic = str(j, "displayPicRaw");
            p.presence = str(j, "presenceState");
            p.online = p.presence.equalsIgnoreCase("Online");
            p.presenceText = str(j, "presenceText");
            if (p.presenceText.isEmpty()) p.presenceText = p.online ? L.t("Online") : L.t("Offline");
            p.following = j.has("isFollowedByCaller") && j.get("isFollowedByCaller").getAsBoolean();
            p.followsMe = j.has("isFollowingCaller") && j.get("isFollowingCaller").getAsBoolean();
            list.add(p);
        }
        return list;
    }

   // ---------------- http helpers ----------------

    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

   private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

   private static HttpResponse<String> post(String url, String formBody) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(formBody)).build();
        return http.send(r, HttpResponse.BodyHandlers.ofString());
    }

   private static JsonObject form(String url, String formBody) throws Exception {
        HttpResponse<String> r = post(url, formBody);
        if (r.statusCode() / 100 != 2) throw new RuntimeException(L.t("Microsoft replied ") + r.statusCode());
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

   private static JsonObject json(String var0, JsonObject var1) throws Exception {
      HttpRequest httprequest = HttpRequest.newBuilder(URI.create(var0))
         .timeout(Duration.ofSeconds(20L))
         .header("Content-Type", "application/json")
         .header("Accept", "application/json")
         .header("x-xbl-contract-version", "1")
         .POST(BodyPublishers.ofString(var1.toString()))
         .build();
      HttpResponse httpresponse = http.send(httprequest, BodyHandlers.ofString());
      if (httpresponse.statusCode() / 100 != 2) {
         String s = httpresponse.headers().firstValue("x-err").orElse("");
         if (s.isEmpty() && httpresponse.body() != null && ((String)httpresponse.body()).contains("XErr")) {
            try {
               s = JsonParser.parseString((String)httpresponse.body()).getAsJsonObject().get("XErr").getAsString();
            } catch (Throwable throwable) {
            }
         }

         throw new RuntimeException(xerr(s, httpresponse.statusCode()));
      } else {
         return JsonParser.parseString((String)httpresponse.body()).getAsJsonObject();
      }
   }

   private static String xerr(String code, int http) {
        return switch (code) {
            case "2148916233" -> L.t("This Microsoft account doesn't have an Xbox profile. Create one at xbox.com and try again.");
            case "2148916235" -> L.t("Xbox Live isn't available in your country.");
            case "2148916236", "2148916237" -> L.t("This account needs adult verification at xbox.com.");
            case "2148916238" -> L.t("This is a child account: an adult must add it to a Microsoft family.");
            default -> L.t("Xbox Live replied ") + http + (code.isEmpty() ? "" : " (" + code + ")");
        };
    }

   private static HttpRequest.Builder base(String url, String contract) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
            .header("Authorization", auth).header("x-xbl-contract-version", contract)
            .header("Accept", "application/json").header("Accept-Language", L.locale().toLanguageTag());
    }

   private static JsonObject get(String url, String contract) throws Exception {
        HttpResponse<String> r = http.send(base(url, contract).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() == 401) { auth = ""; authUntil = 0; ensureAuth(); r = http.send(base(url, contract).GET().build(), HttpResponse.BodyHandlers.ofString()); }
        if (r.statusCode() / 100 != 2) throw new RuntimeException("HTTP " + r.statusCode() + " " + url);
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

   /** Raw bytes for avatar pictures. */
    static byte[] bytes(String url) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET().build();
        HttpResponse<byte[]> res = http.send(r, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() / 100 != 2) throw new RuntimeException("HTTP " + res.statusCode());
        return res.body();
    }

   static {
      try {
         if (Files.exists(MUTED)) {
            for (String s : Files.readAllLines(MUTED)) {
               if (!s.isBlank()) {
                  muted.add(s.trim());
               }
            }
         }
      } catch (Throwable throwable) {
      }

      pending = new ConcurrentHashMap<>();
   }

   static final class Achievement {
      String name = "";
      String desc = "";
      String icon = "";
      String id = "";
      int score;
      boolean done;
      boolean started;
      long unlocked;
      float progress;
      long current;
      long target;
   }

   static final class Person {
      String xuid;
      String gamertag;
      String pic;
      String presence = "";
      String presenceText = "";
      boolean online;
      boolean following;
      boolean followsMe;

      /** Bedrock counts a friend only when both of you follow each other. */
        boolean friend() { return following && followsMe; }
   }

   static final class ProfileData {
      volatile boolean loaded;
      volatile boolean denied;
      volatile boolean blocked;
      volatile int earned;
      volatile int total;
      volatile int scoreEarned;
      volatile int scoreTotal;
      volatile List<XboxLive.Achievement> next = List.of();
      volatile List<XboxLive.Achievement> recent = List.of();
      volatile List<XboxLive.Achievement> all = List.of();
      volatile int inProgress;
   }

   static enum State {
      SIGNED_OUT,
      STARTING,
      WAITING_CODE,
      SIGNING_IN,
      READY,
      ERROR;
   }
}
