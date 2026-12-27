package io.github.magicalwig34653.visualinspector.server

import com.google.gson.GsonBuilder

/** The built inspector script (`browser-extension/dist/inspector.js`), packaged as a plugin resource. */
object InspectorBundle {
    const val RESOURCE = "/visualinspector/inspector.js"
    const val MISSING_MESSAGE =
        "inspector.js is not packaged: run 'npm run build:inspector -w browser-extension' before building the plugin."

    /** Script text, or null when the build did not include it. */
    val source: String? by lazy {
        InspectorBundle::class.java.getResourceAsStream(RESOURCE)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    /** Page bootstrap: the bundle, then a transport bound to `window.__viSend` (JCEF query, set up by the host).
     * [inspect] is the user's current choice, so it
     * survives reloads and page changes; `window.__viReceive.mode(bool)` is the host's toggle (a property, not a new global).
     * [projectRoots] lets framework adapters turn absolute component paths into project-relative ones. The host
     * also learns which files own elements in the page (to match editor files), again whenever the page changes. */
    fun bootstrap(bundle: String, projectRoots: List<String> = emptyList(), inspect: Boolean = true): String = """
(function(){
if(window.__viStarted)return;
$bundle
;if(typeof window.startInspector!=='function')return;
window.__viStarted=true;
var recv=null;
window.__viReceive=function(m){if(recv&&typeof m==='string')recv(m);};
var h=window.startInspector({
  send:function(m){try{window.__viSend(m);}catch(e){}},
  subscribe:function(r){recv=r;return function(){recv=null;};},
  modeChanged:function(o){try{window.__viSend.mode(o?'1':'0');}catch(e){}},
  styles:function(r){try{window.__viSend.styles(r);}catch(e){}},
  highlighted:function(n){try{window.__viSend.highlighted(''+n);}catch(e){}}
},${GsonBuilder().disableHtmlEscaping().create().toJson(projectRoots)});
window.__viReceive.mode=function(o){h.setInspectMode(!!o);};
window.__viReceive.selector=function(s){h.highlightSelector(s);};
window.__viReceive.css=function(p,t){h.applyCss(p,t);};
window.__viReceive.saved=function(p){if(!h.reloadStyles(p))location.reload();};
h.setInspectMode($inspect);
var sent='',listed='',due=0;
function report(){due=0;try{var p=JSON.stringify(h.paths().slice(0,200));if(p!==sent){sent=p;window.__viSend.paths(p);}}catch(e){}
try{var f=JSON.stringify(h.related());if(f!==listed){listed=f;window.__viSend.related(f);}}catch(e){}}
function later(){if(!due)due=setTimeout(report,1000);}
new MutationObserver(later).observe(document.documentElement,{childList:true,subtree:true});
document.addEventListener('load',later,true);
report();
})();
"""
}
