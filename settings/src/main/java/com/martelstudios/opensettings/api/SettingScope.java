package com.martelstudios.opensettings.api;

/**
 * Who a setting's value belongs to.
 */
public enum SettingScope {

    /** One value for the whole server. */
    SERVER,

    /** A value per player, falling back to a server default that admins edit. */
    PLAYER
}
