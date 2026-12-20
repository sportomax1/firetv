/* Keep the grid limited to recognizable streaming services. No network access. */
(function (root) {
  'use strict';
  var rules = [
    ['Amazon Prime Video', /^(?:com\.amazon\.(?:avod|primevideo)(?:\.|$))/, /^(?:amazon prime video|prime video|amazon video|amazon instant video|amazon video on demand)$/],
    ['YouTube TV', /^(?:com\.google\.android\.youtube\.tvunplugged|com\.google\.android\.apps\.youtube\.unplugged|com\.amazon\.firetv\.youtubetv)(?:\.|$)/, /^youtube tv$/],
    ['YouTube', /^(?:com\.google\.android\.youtube(?:\.tv)?|com\.amazon\.firetv\.youtube)(?:$)/, /^youtube$/],
    ['Apple TV', /^(?:com\.apple\.(?:atve|atve\.amazon|tv|appletv))(?:\.|$)/, /^apple tv(?: plus|\+)?$/],
    ['Netflix', /^com\.netflix\.(?:ninja|mediaclient)(?:\.|$)/, /^netflix$/],
    ['Disney+', /^com\.disney\.disneyplus(?:\.|$)/, /^disney(?:\+| plus)$/],
    ['Hulu', /^com\.hulu(?:\.|$)/, /^hulu(?: live tv)?$/],
    ['Max', /^(?:com\.wbd\.stream|com\.hbo\.(?:hbonow|hbomax|max))(?:\.|$)/, /^(?:max|hbo max|hbo now)$/],
    ['Paramount+', /^(?:com\.cbs\.ott|com\.paramountplus)(?:\.|$)/, /^paramount(?:\+| plus)$/],
    ['Peacock', /^com\.peacocktv(?:\.|$)/, /^peacock(?: tv)?$/],
    ['ESPN', /^(?:com\.espn|com\.espn\.score_center)(?:\.|$)/, /^espn(?:\+| plus)?$/],
    ['Fubo', /^tv\.fubo(?:\.|$)/, /^fubo(?:tv| tv)?$/],
    ['Sling TV', /^com\.sling(?:\.|$)/, /^sling(?: tv)?$/],
    ['DIRECTV', /^(?:com\.directv|com\.att\.tv)(?:\.|$)/, /^directv(?: stream)?$/],
    ['Philo', /^(?:com\.philo|tv\.philo)(?:\.|$)/, /^philo$/],
    ['Pluto TV', /^tv\.pluto(?:\.|$)/, /^pluto(?: tv)?$/],
    ['Tubi', /^(?:com\.tubitv|com\.tubi)(?:\.|$)/, /^tubi(?: tv)?$/],
    ['The Roku Channel', /^com\.roku\.web\.trc(?:\.|$)/, /^(?:the )?roku channel$/],
    ['Crunchyroll', /^com\.crunchyroll(?:\.|$)/, /^crunchyroll$/],
    ['Discovery+', /^(?:com\.discovery\.discoveryplus|com\.discoveryplus)(?:\.|$)/, /^discovery(?:\+| plus)$/],
    ['Freevee', /^com\.amazon\.(?:freevee|imdbtv)(?:\.|$)/, /^freevee$/],
    ['Plex', /^com\.plexapp\.android(?:\.|$)/, /^plex$/],
    ['Jellyfin', /^org\.jellyfin\.androidtv(?:\.|$)/, /^jellyfin$/],
    ['DAZN', /^com\.dazn(?:\.|$)/, /^dazn$/],
    ['Twitch', /^tv\.twitch\.android(?:\.|$)/, /^twitch$/],
    ['Fandango at Home', /^(?:air\.com\.vudu\.air\.downloader|com\.vudu)(?:\.|$)/, /^(?:vudu|fandango at home)$/],
    ['Starz', /^com\.starz(?:\.|$)/, /^starz$/],
    ['PBS', /^com\.pbs\.video(?:\.|$)/, /^pbs(?: video)?$/],
    ['PBS KIDS', /^org\.pbskids\.video(?:\.|$)/, /^pbs kids(?: video)?$/],
    ['Xumo Play', /^(?:com\.xumo|com\.xumotv)(?:\.|$)/, /^xumo(?: play)?$/],
    ['BritBox', /^com\.britbox(?:\.|$)/, /^britbox$/],
    ['Kanopy', /^com\.kanopy(?:\.|$)/, /^kanopy$/],
    ['AMC+', /^com\.amcplus(?:\.|$)/, /^amc(?:\+| plus)$/],
    ['Shudder', /^com\.shudder(?:\.|$)/, /^shudder$/],
    ['Acorn TV', /^com\.acorn(?:\.|$)/, /^acorn tv$/],
    ['MLB', /^com\.mlb(?:\.|$)/, /^mlb(?:\.tv| tv)?$/],
    ['NBA', /^com\.nba(?:\.|$)/, /^nba(?: league pass)?$/],
    ['NFL', /^com\.nfl(?:\.|$)/, /^nfl(?:\+| plus| network)?$/],
    ['NHL', /^com\.nhl(?:\.|$)/, /^nhl(?: tv|\.tv)?$/]
  ];
  var additionalLabels = /^(?:abc|nbc|cbs|fox|fox one|fox sports|cbs sports|sportsnet|tsn|bleacher report|wwe|ufc(?: fight pass)?|ufc tv|trutv|tnt|tbs|cnn|cnn max|msnbc|sky news|bbc(?: iplayer| news)?|itvx|all 4|channel 4|my5|haystack(?: news)?|spectrum tv|xfinity stream|frndly(?: tv)?|vidgo|motogp|f1(?: tv)?|formula 1|tennis channel(?: plus)?|golf channel|red bull tv|mubi|criterion channel|curiosity stream|curiositystream|magellan(?:tv| tv)|hoopla|filmrise|sundance now|hallmark(?:\+| plus| movies now)|lifetime|history|a&e|food network(?: go)?|hgtv(?: go)?|tlc(?: go)?|animal planet(?: go)?|investigation discovery(?: go)?|discovery(?: go| channel)?|science channel(?: go)?|travel channel(?: go)?|televisaunivision|vix(?:\+| plus)?|univision(?: now)?|telemundo|rakuten tv|asiancrush|viki|kocowa|sbs on demand|tiktok(?: for tv)?|smarttube(?:next| next)?|nebula|dropout|crackle|showtime(?: anytime)?|boomerang|kidoodle(?:\.tv| tv)?|happy(?:kids| kids)|angel(?: studios)?|pure flix|faithlife tv|newsmax(?:\+| plus)?|rumble|locals|watchfree\+|tablo|hdhomerun|tivimate|ott navigator|stremio)$/;
  function normalize(value) {
    return String(value || '').trim().toLowerCase().replace(/[™®]/g, '').replace(/\s+/g, ' ').trim();
  }
  function classify(app) {
    var pkg = normalize(app.package), name = normalize(app.name);
    // Explicitly exclude music apps, stores and other similarly named utilities.
    if (/\b(?:fantasy|scoreboard|wallpaper|screensaver|game launcher)\b/.test(name) || /(?:^|\.)(?:fantasy|scores|wallpaper|screensaver)(?:\.|$)/.test(pkg) || /^(?:youtube music|amazon music|prime music|spotify|apple music|amazon photos|silk browser|appstore|amazon appstore|downloader|settings)$/.test(name) ||
        /(?:^|\.)(?:music|musicplayer|appstore|photos|settings)(?:\.|$)/.test(pkg)) return null;
    // Check known package and exact name; the more-specific YouTube TV rule is first.
    for (var i=0; i<rules.length; i++) {
      if (rules[i][1].test(pkg) || rules[i][2].test(name)) return rules[i][0];
    }
    if (additionalLabels.test(name)) return String(app.name).trim();
    return null;
  }
  function streamingApps(apps) {
    var out = [], seen = new Set();
    (Array.isArray(apps) ? apps : []).forEach(function (app) {
      if (!app || !app.package || seen.has(app.package)) return;
      var name = classify(app);
      if (!name) return;
      seen.add(app.package);
      out.push(Object.assign({}, app, { name: name }));
    });
    return out.sort(function(a,b) {
      return a.name.localeCompare(b.name, 'en', { sensitivity:'base' }) || a.package.localeCompare(b.package);
    });
  }
  var api = { classify: classify, streamingApps: streamingApps };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  else root.K2Streaming = api;
})(typeof window !== 'undefined' ? window : this);
