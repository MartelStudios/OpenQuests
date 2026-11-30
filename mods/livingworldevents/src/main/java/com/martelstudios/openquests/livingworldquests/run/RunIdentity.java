package com.martelstudios.openquests.livingworldquests.run;

/** Qualifies the world-local token so runs in different worlds cannot share credit. */
public record RunIdentity(String world, long token) {}
