# Lovi Music 0.1.0

Native Java Android app using Media3 ExoPlayer and MediaSessionService. No account, internet, or server required. Import selected audio documents or recursively import a music folder via Android's Storage Access Framework. Original files are not copied or deleted. Metadata and thumbnail art are cached locally. An optional original synthesized 16-second audio demo is generated on-device.

Features: library grouped by song, album, artist; text search; favourites; named playlists; local affinity mix; queue; play next; shuffle/repeat; seek; MediaSession background controls; share metadata or authorised audio through Android share sheet. A queue is capped to 300 tracks around the selected track to avoid oversized IPC calls. Play counts reflect transitions observed while app UI is connected; not a full background scrobble history.

Server adapter planned after identifying the user's existing server (Subsonic/Navidrome, Jellyfin, Plex, or another protocol). No network permission in this beta. Server streaming, download caching, online music discovery and shared profile synchronisation are not yet implemented. No fake connection or catalogue. Test playback, import permissions, screen-off, Bluetooth and lock-screen controls on physical HONOR and Samsung phones.
