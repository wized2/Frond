package com.endroid.frond

/** Ready-made widgets to start from or to show an AI. */
object Templates {
    val all = listOf(
        """{"frond":1,"name":"Wallpaper clock","size":{"cols":4,"rows":2},
"background":{"fill":"@primaryContainer","radius":32},"layers":[
{"type":"clock","x":20,"y":30,"w":360,"h":100,"format":"HH:mm","fontSize":84,"color":"@onPrimaryContainer"},
{"type":"text","x":20,"y":140,"w":360,"h":30,"text":"{dayName}, {day} {monthName}","fontSize":20,"align":"center","fill":"@onPrimaryContainer"}]}""",
        """{"frond":1,"name":"Device rings","size":{"cols":4,"rows":2},
"background":{"fill":"@surface","radius":32},"layers":[
{"type":"arc","x":20,"y":20,"w":160,"h":160,"sweep":"battery * 3.6","stroke":"@primary","strokeWidth":14,"cap":"round"},
{"type":"circle","x":215,"y":55,"w":14,"h":14,"fill":"@primary"},
{"type":"text","x":240,"y":47,"w":140,"h":30,"text":"Battery {battery}%","fontSize":19,"fill":"@onSurface"},
{"type":"arc","x":40,"y":40,"w":120,"h":120,"sweep":"ram * 3.6","stroke":"@tertiary","strokeWidth":14,"cap":"round"},
{"type":"circle","x":215,"y":93,"w":14,"h":14,"fill":"@tertiary"},
{"type":"text","x":240,"y":85,"w":140,"h":30,"text":"Memory {ram}%","fontSize":19,"fill":"@onSurface"},
{"type":"arc","x":60,"y":60,"w":80,"h":80,"sweep":"storage * 3.6","stroke":"@secondary","strokeWidth":14,"cap":"round"},
{"type":"circle","x":215,"y":131,"w":14,"h":14,"fill":"@secondary"},
{"type":"text","x":240,"y":123,"w":140,"h":30,"text":"Storage {storage}%","fontSize":19,"fill":"@onSurface"}]}""",
        """{"frond":1,"name":"New Year countdown","size":{"cols":4,"rows":2},
"background":{"fill":{"type":"linear","angle":135,"colors":["#FF7E5F","#6A3093"]},"radius":32},"layers":[
{"type":"text","x":20,"y":30,"w":360,"h":100,"text":"{if(year % 4 == 0, 366, 365) - yearday + 1}","fontSize":84,"weight":700,"align":"center","fill":"#FFFFFF"},
{"type":"text","x":20,"y":140,"w":360,"h":30,"text":"DAYS UNTIL {year + 1}","fontSize":18,"letterSpacing":0.2,"align":"center","fill":"#FFFFFF"}]}""",
        """{"frond":1,"name":"Hour dots","size":{"cols":4,"rows":1},
"background":{"fill":"#101820","radius":28},"layers":[
{"type":"group","x":20,"y":38,"repeat":24,"layers":[
{"type":"circle","x":"i * 15","y":0,"w":10,"h":24,"fill":"#33FFFFFF"},
{"type":"circle","x":"i * 15","y":0,"w":10,"h":24,"fill":"#FFC857","visible":"i < hour"}]}]}""",
    )
}
