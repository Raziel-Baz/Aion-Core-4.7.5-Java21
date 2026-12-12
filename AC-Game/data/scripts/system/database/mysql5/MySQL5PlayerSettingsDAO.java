/**
 * This file is part of Aion-Lightning <aion-lightning.org>.
 *
 *  Aion-Lightning is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  Aion-Lightning is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details. *
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aion-Lightning.
 *  If not, see <http://www.gnu.org/licenses/>.
 *
 *
 * Credits goes to all Open Source Core Developer Groups listed below
 * Please do not change here something, ragarding the developer credits, except the "developed by XXXX".
 * Even if you edit a lot of files in this source, you still have no rights to call it as "your Core".
 * Everybody knows that this Emulator Core was developed by Aion Lightning 
 * @-Aion-Unique-
 * @-Aion-Lightning
 * @Aion-Engine
 * @Aion-Extreme
 * @Aion-NextGen
 * @Aion-Core Dev.
 */
package mysql5;

import com.aionemu.commons.database.DB;
import com.aionemu.commons.database.DatabaseFactory;
import com.aionemu.commons.database.IUStH;
import com.aionemu.gameserver.dao.MySQL5DAOUtils;
import com.aionemu.gameserver.dao.PlayerSettingsDAO;
import com.aionemu.gameserver.model.gameobjects.PersistentState;
import com.aionemu.gameserver.model.gameobjects.player.Player;
import com.aionemu.gameserver.model.gameobjects.player.PlayerSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * @author ATracer
 */
public class MySQL5PlayerSettingsDAO extends PlayerSettingsDAO {

    private static final Logger log = LoggerFactory.getLogger(MySQL5PlayerSettingsDAO.class);

    /**
     * TODO 1) analyze possibility to zip settings 2) insert/update instead of
     * replace 0 - uisettings 1 - shortcuts 2 - display 3 - deny
     */
    @Override
    public void loadSettings(final Player player) {
        final int playerId = player.getObjectId();
        final PlayerSettings playerSettings = new PlayerSettings();
        try (Connection con = DatabaseFactory.getConnection();
             PreparedStatement statement = con.prepareStatement("SELECT * FROM player_settings WHERE player_id = ?")) {
            statement.setInt(1, playerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int type = resultSet.getInt("settings_type");
                    switch (type) {
                        case 0:
                            playerSettings.setUiSettings(resultSet.getBytes("settings"));
                            break;
                        case 1:
                            playerSettings.setShortcuts(resultSet.getBytes("settings"));
                            break;
                        case 2:
                            playerSettings.setHouseBuddies(resultSet.getBytes("settings"));
                            break;
                        case -1:
                            // La columna settings es de tipo BLOB, pero se almacena como int en el código original
                            // Para mantener compatibilidad, convertimos los bytes a int si es posible
                            byte[] settingsBytes = resultSet.getBytes("settings");
                            if (settingsBytes != null && settingsBytes.length == 4) {
                                int displayValue = ((settingsBytes[0] & 0xFF) << 24) |
                                                   ((settingsBytes[1] & 0xFF) << 16) |
                                                   ((settingsBytes[2] & 0xFF) << 8) |
                                                   (settingsBytes[3] & 0xFF);
                                playerSettings.setDisplay(displayValue);
                            } else {
                                playerSettings.setDisplay(0);
                            }
                            break;
                        case -2:
                            // La columna settings es de tipo BLOB, pero se almacena como int en el código original
                            // Para mantener compatibilidad, convertimos los bytes a int si es posible
                            byte[] denyBytes = resultSet.getBytes("settings");
                            if (denyBytes != null && denyBytes.length == 4) {
                                int denyValue = ((denyBytes[0] & 0xFF) << 24) |
                                               ((denyBytes[1] & 0xFF) << 16) |
                                               ((denyBytes[2] & 0xFF) << 8) |
                                               (denyBytes[3] & 0xFF);
                                playerSettings.setDeny(denyValue);
                            } else {
                                playerSettings.setDeny(0);
                            }
                            break;
                    }
                }
            }
        } catch (Exception e) {
            log.error("Could not restore PlayerSettings data for player " + playerId + " from DB: " + e.getMessage(), e);
        }
        playerSettings.setPersistentState(PersistentState.UPDATED);
        player.setPlayerSettings(playerSettings);
    }

    @Override
    public void saveSettings(final Player player) {
        final int playerId = player.getObjectId();

        PlayerSettings playerSettings = player.getPlayerSettings();
        if (playerSettings.getPersistentState() == PersistentState.UPDATED) {
            return;
        }

        final byte[] uiSettings = playerSettings.getUiSettings();
        final byte[] shortcuts = playerSettings.getShortcuts();
        final byte[] houseBuddies = playerSettings.getHouseBuddies();
        final int display = playerSettings.getDisplay();
        final int deny = playerSettings.getDeny();

        if (uiSettings != null) {
            DB.insertUpdate("REPLACE INTO player_settings values (?, ?, ?)", new IUStH() {
                @Override
                public void handleInsertUpdate(PreparedStatement stmt) throws SQLException {
                    stmt.setInt(1, playerId);
                    stmt.setInt(2, 0);
                    stmt.setBytes(3, uiSettings);
                    stmt.execute();
                }
            });
        }

        if (shortcuts != null) {
            DB.insertUpdate("REPLACE INTO player_settings values (?, ?, ?)", new IUStH() {
                @Override
                public void handleInsertUpdate(PreparedStatement stmt) throws SQLException {
                    stmt.setInt(1, playerId);
                    stmt.setInt(2, 1);
                    stmt.setBytes(3, shortcuts);
                    stmt.execute();
                }
            });
        }

        if (houseBuddies != null) {
            DB.insertUpdate("REPLACE INTO player_settings values (?, ?, ?)", new IUStH() {
                @Override
                public void handleInsertUpdate(PreparedStatement stmt) throws SQLException {
                    stmt.setInt(1, playerId);
                    stmt.setInt(2, 2);
                    stmt.setBytes(3, houseBuddies);
                    stmt.execute();
                }
            });
        }

        DB.insertUpdate("REPLACE INTO player_settings values (?, ?, ?)", new IUStH() {
            @Override
            public void handleInsertUpdate(PreparedStatement stmt) throws SQLException {
                stmt.setInt(1, playerId);
                stmt.setInt(2, -1);
                // Convertimos el int a bytes para almacenar en la columna BLOB
                byte[] displayBytes = new byte[4];
                displayBytes[0] = (byte) ((display >> 24) & 0xFF);
                displayBytes[1] = (byte) ((display >> 16) & 0xFF);
                displayBytes[2] = (byte) ((display >> 8) & 0xFF);
                displayBytes[3] = (byte) (display & 0xFF);
                stmt.setBytes(3, displayBytes);
                stmt.execute();
            }
        });

        DB.insertUpdate("REPLACE INTO player_settings values (?, ?, ?)", new IUStH() {
            @Override
            public void handleInsertUpdate(PreparedStatement stmt) throws SQLException {
                stmt.setInt(1, playerId);
                stmt.setInt(2, -2);
                // Convertimos el int a bytes para almacenar en la columna BLOB
                byte[] denyBytes = new byte[4];
                denyBytes[0] = (byte) ((deny >> 24) & 0xFF);
                denyBytes[1] = (byte) ((deny >> 16) & 0xFF);
                denyBytes[2] = (byte) ((deny >> 8) & 0xFF);
                denyBytes[3] = (byte) (deny & 0xFF);
                stmt.setBytes(3, denyBytes);
                stmt.execute();
            }
        });

    }

    @Override
    public boolean supports(String databaseName, int majorVersion, int minorVersion) {
        return MySQL5DAOUtils.supports(databaseName, majorVersion, minorVersion);
    }
}
