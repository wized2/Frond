package com.endroid.frond

/** Ready-made widgets to start from or to show an AI. */
object Templates {
    val all = listOf(
        """{"frond":1,"name":"Wallpaper clock","size":{"cols":4,"rows":2},
"background":{"fill":"@primaryContainer","radius":32},"layers":[
{"type":"clock","x":20,"y":30,"w":360,"h":100,"format":"HH:mm","fontSize":84,"color":"@onPrimaryContainer"},
{"type":"text","x":20,"y":140,"w":360,"h":30,"text":"{dayName}, {day} {monthName}","fontSize":20,"align":"center","fill":"@onPrimaryContainer"}]}""",
        """{"frond":1,"name":"Device rings","size":{"cols":2,"rows":2},
"background":{"fill":"@surface","radius":32},"layers":[
{"type":"arc","x":20,"y":20,"w":160,"h":160,"sweep":"battery * 3.6","stroke":"@primary","strokeWidth":14,"cap":"round"},
{"type":"arc","x":40,"y":40,"w":120,"h":120,"sweep":"ram * 3.6","stroke":"@tertiary","strokeWidth":14,"cap":"round"},
{"type":"arc","x":60,"y":60,"w":80,"h":80,"sweep":"storage * 3.6","stroke":"@secondary","strokeWidth":14,"cap":"round"},
{"type":"text","x":60,"y":85,"w":80,"h":30,"text":"{battery}","fontSize":22,"weight":700,"align":"center","fill":"@onSurface"}]}""",
        """{"frond":1,"name":"Sunset countdown","size":{"cols":4,"rows":2},
"background":{"fill":{"type":"linear","angle":135,"colors":["#FF7E5F","#6A3093"]},"radius":32},"layers":[
{"type":"text","x":20,"y":35,"w":360,"h":30,"text":"UNTIL NEW YEAR","fontSize":18,"letterSpacing":0.2,"align":"center","fill":"#FFFFFF"},
{"type":"timer","x":20,"y":75,"w":360,"h":90,"target":"2028-01-01","fontSize":56,"color":"#FFFFFF"}]}""",
        """{"frond":1,"name":"Hour dots","size":{"cols":4,"rows":1},
"background":{"fill":"#101820","radius":28},"layers":[
{"type":"group","x":20,"y":38,"repeat":24,"layers":[
{"type":"circle","x":"i * 15","y":0,"w":10,"h":24,"fill":"#33FFFFFF"},
{"type":"circle","x":"i * 15","y":0,"w":10,"h":24,"fill":"#FFC857","visible":"i < hour"}]}]}""",
    )
}
