package cc.polyfrost.oneconfig.utils.hypixel;

public class LocrawInfo {
    private final String serverId;
    private final String gameMode;
    private final String mapName;
    private String rawGameType = "";

    public LocrawInfo(String serverId, String gameMode, String mapName, String rawGameType) {
        this(serverId, gameMode, mapName);
        this.rawGameType = rawGameType;
    }

    public GameType getGameType() {
        return GameType.getFromLocraw(rawGameType);
    }

    public String getRawGameType() {
        return rawGameType;
    }

    public LocrawInfo(String serverId, String gameMode, String mapName) {
        this.serverId = serverId;
        this.gameMode = gameMode;
        this.mapName = mapName;
    }

    public String getServerId() {
        return serverId;
    }

    public String getGameMode() {
        return gameMode;
    }

    public String getMapName() {
        return mapName;
    }

    public enum GameType {
        UNKNOWN(""),
        LIMBO("LIMBO"),
        BEDWARS("BEDWARS"),
        SKYWARS("SKYWARS"),
        PROTOTYPE("PROTOTYPE"),
        SKYBLOCK("SKYBLOCK"),
        MAIN("MAIN"),
        MURDER_MYSTERY("MURDER_MYSTERY"),
        HOUSING("HOUSING"),
        ARCADE_GAMES("ARCADE"),
        BUILD_BATTLE("BUILD_BATTLE"),
        DUELS("DUELS"),
        PIT("PIT"),
        UHC_CHAMPIONS("UHC"),
        SPEED_UHC("SPEED_UHC"),
        TNT_GAMES("TNTGAMES"),
        CLASSIC_GAMES("LEGACY"),
        COPS_AND_CRIMS("MCGO"),
        BLITZ_SG("SURVIVAL_GAMES"),
        MEGA_WALLS("WALLS3"),
        SMASH_HEROES("SUPER_SMASH"),
        WARLORDS("BATTLEGROUND"),
        DROPPER(""),
        WOOL_WARS("WOOL_GAMES"),
        VAMPIREZ("VAMPIREZ"),
        PAINTBALL("PAINTBALL"),
        QUAKE("QUAKECRAFT"),
        WALLS("WALLS"),
        TURBO_KART_RACERS("GINGERBREAD"),
        ARENA("ARENA"),
        REPLAY("REPLAY");

        private final String serverName;

        GameType(String serverName) {
            this.serverName = serverName;
        }

        public static GameType getFromLocraw(String gameType) {
            for (GameType type : values()) if (type.serverName.equals(gameType)) return type;
            return UNKNOWN;
        }

        public String getServerName() {
            return serverName;
        }
    }
}
