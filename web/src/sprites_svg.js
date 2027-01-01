// Crisp cel-shaded 2D anime vector SVGs for trainers, Pokéballs, and items (zero pixel art)
window.AnimeSVG = {
  pokeball(variant = 'poke', size = 36) {
    const top = variant === 'great' ? '#1E73E8' : '#EE3038';
    const topHi = variant === 'great' ? '#58A8FF' : '#FF7278';
    const topShade = variant === 'great' ? '#0D4399' : '#A9141C';
    const stripes = variant === 'great'
      ? `<path d="M12 24 L28 38 L22 44 L8 31 Z" fill="#F0323C" stroke="#1E1826" stroke-width="1.6"/>
         <path d="M88 24 L72 38 L78 44 L92 31 Z" fill="#F0323C" stroke="#1E1826" stroke-width="1.6"/>`
      : '';
    return `<svg viewBox="0 0 100 100" width="${size}" height="${size}" aria-hidden="true">
      <defs>
        <linearGradient id="pbTop_${variant}" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="${topHi}"/>
          <stop offset="48%" stop-color="${top}"/>
          <stop offset="100%" stop-color="${topShade}"/>
        </linearGradient>
        <linearGradient id="pbBot" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#FFFFFF"/>
          <stop offset="70%" stop-color="#E9EEF5"/>
          <stop offset="100%" stop-color="#C5CFDE"/>
        </linearGradient>
      </defs>
      <circle cx="50" cy="50" r="44" fill="url(#pbBot)" stroke="#1E1826" stroke-width="5"/>
      <path d="M6 50 A44 44 0 0 1 94 50 Z" fill="url(#pbTop_${variant})" stroke="#1E1826" stroke-width="5"/>
      ${stripes}
      <path d="M7 46 Q50 54 93 46 L93 55 Q50 62 7 55 Z" fill="#231F2E"/>
      <circle cx="50" cy="52" r="14" fill="#FFFFFF" stroke="#1E1826" stroke-width="5"/>
      <circle cx="50" cy="52" r="7" fill="#EAF4FF" stroke="#4D5B70" stroke-width="2.2"/>
      <ellipse cx="32" cy="24" rx="14" ry="7" transform="rotate(-24 32 24)" fill="rgba(255,255,255,0.68)"/>
      <circle cx="46" cy="48" r="2.2" fill="#FFFFFF"/>
    </svg>`;
  },

  potion(variant = 'potion', size = 36) {
    const body = variant === 'super' ? '#E84D8A' : '#8A6BE8';
    const light = variant === 'super' ? '#FF9CC2' : '#C6B3FF';
    return `<svg viewBox="0 0 100 100" width="${size}" height="${size}" aria-hidden="true">
      <rect x="38" y="10" width="24" height="14" rx="4" fill="#465369" stroke="#1E1826" stroke-width="4.5"/>
      <path d="M28 24 L72 24 L78 44 L78 82 Q78 90 68 90 L32 90 Q22 90 22 82 L22 44 Z" fill="${body}" stroke="#1E1826" stroke-width="5"/>
      <path d="M28 32 L46 32 L44 82 L30 82 Z" fill="${light}" opacity="0.5"/>
      <rect x="32" y="50" width="36" height="22" rx="5" fill="#FFFFFF" stroke="#1E1826" stroke-width="3.2"/>
      <path d="M50 55 L50 67 M44 61 L56 61" stroke="${body}" stroke-width="4.5" stroke-linecap="round"/>
      <ellipse cx="50" cy="14" rx="8" ry="2.2" fill="#8C9DB8"/>
    </svg>`;
  },

  heroTrainerSVG(w = 64, h = 88) {
    // Stylized modern cel-shaded anime trainer boy (crisp vector lines, glossy hair & cap)
    return `<svg viewBox="0 0 100 138" width="${w}" height="${h}" aria-hidden="true">
      <defs>
        <linearGradient id="hJacket" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#3C92FF"/>
          <stop offset="55%" stop-color="#1E66D6"/>
          <stop offset="100%" stop-color="#134296"/>
        </linearGradient>
        <linearGradient id="hCap" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#FF545C"/>
          <stop offset="100%" stop-color="#D41B27"/>
        </linearGradient>
        <linearGradient id="hSkin" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#FFE0C2"/>
          <stop offset="100%" stop-color="#F2BA8F"/>
        </linearGradient>
      </defs>
      <!-- Backpack peeking behind -->
      <rect x="20" y="56" width="60" height="38" rx="14" fill="#F2B824" stroke="#1D1924" stroke-width="4"/>
      <rect x="24" y="62" width="52" height="10" rx="5" fill="#FFDA66" opacity="0.7"/>
      <!-- Legs -->
      <g class="leg-left">
        <path d="M35 94 L33 118" stroke="#1D1924" stroke-width="16" stroke-linecap="round"/>
        <path d="M35 94 L33 118" stroke="#2D3C54" stroke-width="9.5" stroke-linecap="round"/>
        <path d="M23 122 Q34 114 44 123 Q44 131 33 131 Q22 131 23 122 Z" fill="#EE363E" stroke="#1D1924" stroke-width="3.8"/>
        <path d="M26 125 L41 125" stroke="#FFFFFF" stroke-width="2.6" stroke-linecap="round"/>
      </g>
      <g class="leg-right">
        <path d="M64 94 L66 118" stroke="#1D1924" stroke-width="16" stroke-linecap="round"/>
        <path d="M64 94 L66 118" stroke="#2D3C54" stroke-width="9.5" stroke-linecap="round"/>
        <path d="M55 123 Q66 114 77 122 Q78 131 67 131 Q56 131 55 123 Z" fill="#EE363E" stroke="#1D1924" stroke-width="3.8"/>
        <path d="M58 125 L73 125" stroke="#FFFFFF" stroke-width="2.6" stroke-linecap="round"/>
      </g>
      <!-- Torso / Blue Anime Jacket -->
      <path d="M28 56 Q50 51 72 56 L76 96 Q50 102 24 96 Z" fill="url(#hJacket)" stroke="#1D1924" stroke-width="4" stroke-linejoin="round"/>
      <path d="M44 55 L56 55 L55 96 L45 96 Z" fill="#1F2430"/>
      <path d="M41 56 L45 95 M59 56 L55 95" stroke="#FFFFFF" stroke-width="4" stroke-linecap="round"/>
      <path d="M31 55 Q50 64 69 55" fill="none" stroke="#FFFFFF" stroke-width="4.5" stroke-linecap="round"/>
      <!-- Arms -->
      <g class="arm-left">
        <path d="M29 61 Q19 74 22 88" fill="none" stroke="#1D1924" stroke-width="15" stroke-linecap="round"/>
        <path d="M29 61 Q19 74 22 88" fill="none" stroke="#2A7CEB" stroke-width="8.5" stroke-linecap="round"/>
        <circle cx="22" cy="91" r="6.5" fill="url(#hSkin)" stroke="#1D1924" stroke-width="3.2"/>
      </g>
      <g class="arm-right">
        <path d="M71 61 Q82 74 79 88" fill="none" stroke="#1D1924" stroke-width="15" stroke-linecap="round"/>
        <path d="M71 61 Q82 74 79 88" fill="none" stroke="#2A7CEB" stroke-width="8.5" stroke-linecap="round"/>
        <circle cx="79" cy="91" r="6.5" fill="url(#hSkin)" stroke="#1D1924" stroke-width="3.2"/>
        <!-- Mini Pokeball held -->
        <circle cx="82" cy="91" r="7" fill="#FFFFFF" stroke="#1D1924" stroke-width="2.6"/>
        <path d="M75 91 A7 7 0 0 1 89 91 Z" fill="#EE3038" stroke="#1D1924" stroke-width="2.4"/>
        <circle cx="82" cy="91" r="2.2" fill="#FFFFFF" stroke="#1D1924" stroke-width="1.6"/>
      </g>
      <!-- Head -->
      <circle cx="50" cy="36" r="22" fill="url(#hSkin)" stroke="#1D1924" stroke-width="4"/>
      <!-- Spiky dark anime hair tufts -->
      <path d="M26 32 L17 41 L29 41 L24 49 L35 45 Z" fill="#1F2430" stroke="#1D1924" stroke-width="2.8" stroke-linejoin="round"/>
      <path d="M74 32 L83 41 L71 41 L76 49 L65 45 Z" fill="#1F2430" stroke="#1D1924" stroke-width="2.8" stroke-linejoin="round"/>
      <!-- Eyes -->
      <ellipse cx="42" cy="37" rx="4" ry="5.5" fill="#1F1926"/>
      <ellipse cx="58" cy="37" rx="4" ry="5.5" fill="#1F1926"/>
      <circle cx="43.5" cy="35" r="1.9" fill="#FFFFFF"/>
      <circle cx="59.5" cy="35" r="1.9" fill="#FFFFFF"/>
      <path d="M40 44 Q43 45.5 41 44" fill="none" stroke="#F08A7C" stroke-width="2"/>
      <!-- Confident anime smile -->
      <path d="M45 48 Q50 53 56 47" fill="none" stroke="#4D291C" stroke-width="2.6" stroke-linecap="round"/>
      <!-- Iconic Red & White Cap -->
      <path d="M25 27 Q27 6 50 6 Q73 6 75 27 Z" fill="url(#hCap)" stroke="#1D1924" stroke-width="4"/>
      <path d="M35 25 Q37 11 50 11 Q63 11 65 25 Z" fill="#FFFFFF" stroke="#1D1924" stroke-width="2.2"/>
      <!-- Emblem swoosh -->
      <path d="M43 21 Q50 13 57 21 Q50 18 43 21 Z" fill="#1E73E8"/>
      <!-- Cap Brim -->
      <path d="M24 27 Q50 36 78 27 Q76 21 50 22 Q26 21 24 27 Z" fill="#E3242E" stroke="#1D1924" stroke-width="3.6" stroke-linejoin="round"/>
      <ellipse cx="42" cy="14" rx="7" ry="3" fill="rgba(255,255,255,0.6)"/>
    </svg>`;
  },

  rivalTrainerSVG(w = 68, h = 92) {
    return `<svg viewBox="0 0 100 138" width="${w}" height="${h}" aria-hidden="true">
      <defs>
        <linearGradient id="rJacket" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#6B4FD8"/>
          <stop offset="60%" stop-color="#452C9E"/>
          <stop offset="100%" stop-color="#281663"/>
        </linearGradient>
        <linearGradient id="rHair" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#8A4A2F"/>
          <stop offset="100%" stop-color="#4D2414"/>
        </linearGradient>
        <linearGradient id="rSkin" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#FFE0C2"/>
          <stop offset="100%" stop-color="#F2B88C"/>
        </linearGradient>
      </defs>
      <!-- Legs -->
      <path d="M37 94 L33 121" stroke="#1D1924" stroke-width="15" stroke-linecap="round"/>
      <path d="M37 94 L33 121" stroke="#2D2B42" stroke-width="9" stroke-linecap="round"/>
      <path d="M24 123 Q34 115 44 123 Q44 132 33 132 Q22 132 24 123 Z" fill="#3B425C" stroke="#1D1924" stroke-width="3.6"/>
      <path d="M63 94 L67 121" stroke="#1D1924" stroke-width="15" stroke-linecap="round"/>
      <path d="M63 94 L67 121" stroke="#2D2B42" stroke-width="9" stroke-linecap="round"/>
      <path d="M56 123 Q66 115 77 123 Q78 132 67 132 Q56 132 56 123 Z" fill="#3B425C" stroke="#1D1924" stroke-width="3.6"/>
      <!-- Sleek Rival Indigo Jacket & Scarf Collar -->
      <path d="M27 56 Q50 50 73 56 L77 98 Q50 103 23 98 Z" fill="url(#rJacket)" stroke="#1D1924" stroke-width="4"/>
      <path d="M41 55 L59 55 L57 98 L43 98 Z" fill="#FFFFFF"/>
      <path d="M32 53 Q50 67 68 53" fill="none" stroke="#F5C042" stroke-width="5.5" stroke-linecap="round"/>
      <!-- Confident Arms -->
      <path d="M28 60 Q14 72 28 84" fill="none" stroke="#1D1924" stroke-width="14.5" stroke-linecap="round"/>
      <path d="M28 60 Q14 72 28 84" fill="none" stroke="#5B3EC4" stroke-width="8" stroke-linecap="round"/>
      <circle cx="30" cy="84" r="6" fill="url(#rSkin)" stroke="#1D1924" stroke-width="3"/>
      <path d="M72 60 Q85 52 84 40" fill="none" stroke="#1D1924" stroke-width="14.5" stroke-linecap="round"/>
      <path d="M72 60 Q85 52 84 40" fill="none" stroke="#5B3EC4" stroke-width="8" stroke-linecap="round"/>
      <!-- Held Pokeball -->
      <circle cx="84" cy="36" r="8.5" fill="#FFFFFF" stroke="#1D1924" stroke-width="3"/>
      <path d="M75.5 36 A8.5 8.5 0 0 1 92.5 36 Z" fill="#EE3038" stroke="#1D1924" stroke-width="2.6"/>
      <circle cx="84" cy="36" r="2.6" fill="#FFFFFF" stroke="#1D1924" stroke-width="1.8"/>
      <!-- Head -->
      <circle cx="50" cy="35" r="21.5" fill="url(#rSkin)" stroke="#1D1924" stroke-width="4"/>
      <!-- Sharp Spiky Rival Hair -->
      <path d="M26 32 L16 24 L29 22 L22 9 L39 14 L48 2 L57 15 L73 7 L68 22 L84 22 L73 34 L72 27 Q50 18 28 28 Z" fill="url(#rHair)" stroke="#1D1924" stroke-width="3.6" stroke-linejoin="round"/>
      <ellipse cx="44" cy="14" rx="8" ry="3" fill="#B56E4B" opacity="0.7"/>
      <!-- Sharp Smirk Eyes -->
      <path d="M36 33 L46 35.5" stroke="#1D1924" stroke-width="2.8" stroke-linecap="round"/>
      <path d="M64 33 L54 35.5" stroke="#1D1924" stroke-width="2.8" stroke-linecap="round"/>
      <ellipse cx="42" cy="39" rx="3.8" ry="4.8" fill="#1F2430"/>
      <ellipse cx="58" cy="39" rx="3.8" ry="4.8" fill="#1F2430"/>
      <circle cx="43.5" cy="37.5" r="1.6" fill="#FFFFFF"/>
      <circle cx="59.5" cy="37.5" r="1.6" fill="#FFFFFF"/>
      <path d="M44 48 Q52 50 58 45" fill="none" stroke="#4D291C" stroke-width="2.6" stroke-linecap="round"/>
    </svg>`;
  },

  badgeIcon(size = 26) {
    return `<svg viewBox="0 0 64 64" width="${size}" height="${size}" aria-hidden="true">
      <polygon points="32,4 40,22 60,24 45,38 49,58 32,47 15,58 19,38 4,24 24,22" fill="#FFD12E" stroke="#5A3900" stroke-width="3.5" stroke-linejoin="round"/>
      <polygon points="32,12 37,25 51,26 40,36 43,50 32,42 21,50 24,36 13,26 27,25" fill="#FFF199"/>
    </svg>`;
  }
};
