package com.rustbrowser.app;

public class WotScripts {
    public static final String COSMETIC_JS =
            "(function(){if(!window.WotBridge)return;function a(){var c={},i={};"
            + "document.querySelectorAll('[class],[id]').forEach(function(e){if(e.id)i[e.id]=1;"
            + "if(typeof e.className==='string'&&e.className)e.className.split(/\\s+/).forEach(function(x){if(x)c[x]=1;});});"
            + "var css=window.WotBridge.getCosmeticCss(location.href,Object.keys(c).join(','),Object.keys(i).join(','));"
            + "if(location.hostname.indexOf('duckduckgo.com')!==-1)"
            + "css+='\\n[data-testid=\"mobile-app-banner\"],.js-badge-link,.badge-link,.ddg-extension-hide,.header--aside__msg,.onboarding-ed,.atb-banner,.js-side-promo{display:none!important}\\n';"
            + "if(!css)return;var s=document.getElementById('wot-ad-css');"
            + "if(!s){s=document.createElement('style');s.id='wot-ad-css';(document.head||document.documentElement).appendChild(s);}"
            + "if(s.textContent!==css)s.textContent=css;}a();"
            + "if(!window.__wotObs&&window.MutationObserver&&document.documentElement){window.__wotObs=1;var t=null;"
            + "new MutationObserver(function(){if(t)return;t=setTimeout(function(){t=null;a();},150);})"
            + ".observe(document.documentElement,{childList:true,subtree:true});}})();";

    public static final String YT_BG_JS =
            "(function(){if(window.__wotBg||location.hostname.indexOf('youtube.com')===-1)return;window.__wotBg=1;"
            + "try{Object.defineProperty(document,'hidden',{get:function(){return false;},configurable:true});"
            + "Object.defineProperty(document,'visibilityState',{get:function(){return 'visible';},configurable:true});"
            + "Object.defineProperty(document,'webkitHidden',{get:function(){return false;},configurable:true});"
            + "Object.defineProperty(document,'webkitVisibilityState',{get:function(){return 'visible';},configurable:true});}catch(e){}"
            + "['visibilitychange','webkitvisibilitychange','pagehide'].forEach(function(ev){"
            + "window.addEventListener(ev,function(e){e.stopImmediatePropagation();},true);"
            + "document.addEventListener(ev,function(e){e.stopImmediatePropagation();},true);});})();";

    public static final String YT_AD_JS =
            "(function(){if(location.hostname.indexOf('youtube.com')===-1)return;"
            + "if(!window.__wotYtJson){window.__wotYtJson=1;var op=JSON.parse;JSON.parse=function(){"
            + "var r=op.apply(this,arguments);try{if(r&&typeof r==='object'){"
            + "if(r.adPlacements)r.adPlacements=[];if(r.playerAds)r.playerAds=[];if(r.adSlots)r.adSlots=[];}}catch(e){}return r;};}"
            + "if(!document.getElementById('wot-yt-css')){var st=document.createElement('style');st.id='wot-yt-css';"
            + "st.textContent='ytd-ad-slot-renderer,ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,"
            + "ytm-companion-ad-renderer,ytd-promoted-sparkles-web-renderer,ytd-banner-promo-renderer,"
            + "ytm-statement-banner-renderer,.ytp-ad-overlay-container,.ytp-ad-text-overlay,.ad-container,"
            + ".ytp-ad-player-overlay-instream-info{display:none!important}';"
            + "(document.head||document.documentElement).appendChild(st);}"
            + "if(window.__wotYtLoop)return;window.__wotYtLoop=1;"
            + "setInterval(function(){var ad=document.querySelector('.ad-showing,.ad-interrupting');"
            + "var v=document.querySelector('video');if(ad){if(!window.__wotInAd&&v){window.__wotPrevMuted=v.muted;window.__wotInAd=1;}"
            + "if(v){v.muted=true;if(isFinite(v.duration)&&v.duration>0&&v.currentTime<v.duration-0.1)v.currentTime=v.duration;}"
            + "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,.videoAdUiSkipButton');"
            + "if(sk)sk.click();}else if(window.__wotInAd){if(v)v.muted=!!window.__wotPrevMuted;window.__wotInAd=0;}},300);})();";

    public static String buildHomeHtml(WotStore store) {
        StringBuilder enginesHtml = new StringBuilder();
        for (String[] e : WotStore.ENGINES) {
            boolean sel = e[0].equals(store.engineId);
            enginesHtml.append("<button type='button' class='ep")
                    .append(sel ? " on" : "")
                    .append("' onclick=\"eng('").append(e[0]).append("')\">")
                    .append(e[1]).append("</button>");
        }
        String swClass = store.adblock ? "sw on" : "sw";
        String stText = store.adblock
                ? "Включена · заблокировано: " + store.totalBlocked.get()
                : "Выключена · нажмите, чтобы включить";

        return "<!DOCTYPE html><html lang='ru'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1'><style>"
                + "*{box-sizing:border-box;margin:0;padding:0;-webkit-tap-highlight-color:transparent}"
                + "body{min-height:100vh;font-family:-apple-system,Roboto,sans-serif;color:#F8FAFC;background:#070A12;"
                + "overflow-x:hidden;display:flex;align-items:center;justify-content:center;padding:20px 16px;position:relative}"
                + ".o{position:fixed;border-radius:50%;filter:blur(72px);opacity:.5;z-index:0;animation:f 12s ease-in-out infinite alternate}"
                + ".o1{width:250px;height:250px;background:radial-gradient(circle,#38BDF8,#2563EB);top:-70px;left:-60px}"
                + ".o2{width:270px;height:270px;background:radial-gradient(circle,#A855F7,#4F46E5);bottom:-80px;right:-70px;animation-delay:-4s}"
                + "@keyframes f{0%{transform:translate(0,0) scale(1)}100%{transform:translate(16px,-18px) scale(1.07)}}"
                + ".g{position:relative;z-index:1;width:100%;max-width:440px;padding:24px 18px 20px;border-radius:30px;"
                + "background:linear-gradient(155deg,rgba(255,255,255,.16),rgba(255,255,255,.04));"
                + "backdrop-filter:blur(28px) saturate(180%);-webkit-backdrop-filter:blur(28px) saturate(180%);"
                + "border:1px solid rgba(255,255,255,.24);box-shadow:0 24px 54px rgba(0,0,0,.52),inset 0 1px 0 rgba(255,255,255,.35)}"
                + ".brand{text-align:center;margin-bottom:18px}"
                + "h1{font-size:34px;font-weight:800;letter-spacing:4px;"
                + "background:linear-gradient(180deg,#FFFFFF,#94A3B8);-webkit-background-clip:text;-webkit-text-fill-color:transparent}"
                + ".sub{font-size:12px;color:#94A3B8;margin-top:4px}"
                + ".erow{display:flex;gap:7px;overflow-x:auto;padding-bottom:10px;scrollbar-width:none}"
                + ".erow::-webkit-scrollbar{display:none}"
                + ".ep{flex:0 0 auto;border:1px solid rgba(255,255,255,.2);border-radius:14px;padding:7px 12px;font-size:12px;"
                + "color:#CBD5E1;background:rgba(255,255,255,.08)}"
                + ".ep.on{color:#FFF;border-color:rgba(255,255,255,.45);background:linear-gradient(135deg,rgba(56,189,248,.85),rgba(99,102,241,.85))}"
                + ".s{display:flex;align-items:center;gap:8px;padding:6px 6px 6px 14px;border-radius:20px;background:rgba(10,14,26,.52);border:1px solid rgba(255,255,255,.22)}"
                + ".s input{flex:1;min-width:0;border:none;outline:none;background:transparent;color:#FFF;font-size:15px;padding:8px 0}"
                + ".s input::placeholder{color:rgba(226,232,240,.55)}"
                + ".s button{border:none;border-radius:14px;padding:10px 15px;font-size:14px;font-weight:600;color:#FFF;"
                + "background:linear-gradient(135deg,#38BDF8,#6366F1)}"
                + ".card{margin-top:14px;display:flex;align-items:center;justify-content:space-between;gap:12px;padding:14px 16px;"
                + "border-radius:20px;background:linear-gradient(160deg,rgba(255,255,255,.13),rgba(255,255,255,.04));border:1px solid rgba(255,255,255,.18)}"
                + ".ct{font-size:14px;font-weight:600;color:#FFF}.cs{font-size:11px;color:#94A3B8;margin-top:3px}"
                + ".sw{width:46px;height:26px;border-radius:99px;background:rgba(148,163,184,.35);position:relative;flex-shrink:0;transition:.2s}"
                + ".sw:after{content:'';position:absolute;top:3px;left:3px;width:20px;height:20px;border-radius:50%;background:#FFF;transition:.2s}"
                + ".sw.on{background:#22C55E}.sw.on:after{left:23px}"
                + ".btns{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:12px}"
                + ".act{display:flex;flex-direction:column;align-items:flex-start;gap:4px;padding:13px 14px;border-radius:20px;"
                + "text-decoration:none;color:#FFF;background:linear-gradient(160deg,rgba(255,255,255,.14),rgba(255,255,255,.04));"
                + "border:1px solid rgba(255,255,255,.18)}"
                + ".act:active,.card:active{transform:scale(.97)}.ai{font-size:18px}.at{font-size:13px;font-weight:600}.as{font-size:11px;color:#94A3B8}"
                + "</style></head><body>"
                + "<div class='o o1'></div><div class='o o2'></div><div class='g'>"
                + "<div class='brand'><h1>WOT</h1><div class='sub'>Поиск: " + store.engineName() + "</div></div>"
                + "<div class='erow'>" + enginesHtml + "</div>"
                + "<form class='s' onsubmit='go(event)'><input id='q' placeholder='Поиск или адрес сайта' autocomplete='off'><button>Найти</button></form>"
                + "<div class='card' onclick='tog()'><div><div class='ct'>Защита от рекламы и слежки</div><div class='cs'>" + stText + "</div></div><div class='" + swClass + "'></div></div>"
                + "<div class='btns'>"
                + "<a class='act' href='#' onclick='test();return false'><span class='ai'>🛡</span><span class='at'>Тест защиты</span><span class='as'>Реклама и слежка</span></a>"
                + "<a class='act' href='#' onclick='upd();return false'><span class='ai'>⬇</span><span class='at'>Обновление</span><span class='as'>Свежий WOT.apk</span></a>"
                + "</div></div>"
                + "<script>"
                + "function go(e){e.preventDefault();var v=document.getElementById('q').value.trim();if(v&&window.WotBridge)WotBridge.openFromHome(v);}"
                + "function eng(id){if(window.WotBridge)WotBridge.setEngine(id);}"
                + "function tog(){if(window.WotBridge)WotBridge.toggleAdblock();}"
                + "function test(){if(window.WotBridge)WotBridge.openFromHome('" + WotStore.TEST_URL + "');}"
                + "function upd(){if(window.WotBridge)WotBridge.downloadUpdate();}"
                + "</script></body></html>";
    }
}
