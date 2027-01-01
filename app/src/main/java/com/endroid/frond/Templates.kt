package com.endroid.frond

/** Ready-made widgets to start from or to show an AI. */
object Templates {
    val all = listOf(
        """{"frond": 1, "name": "Aurora clock", "size": {"cols": 4, "rows": 2}, "background": {"fill": {"type": "linear", "angle": 135, "colors": ["#0B1026", "#1B1F4B"]}, "radius": 36}, "layers": [{"type": "circle", "x": -40, "y": -70, "w": 220, "h": 220, "fill": {"type": "radial", "angle": 135, "colors": ["#8A7CFFE8", "#007CFFE8"]}}, {"type": "circle", "x": 220, "y": 20, "w": 240, "h": 240, "fill": {"type": "radial", "angle": 135, "colors": ["#99FF5FA2", "#00FF5FA2"]}}, {"type": "clock", "x": 24, "y": 28, "w": 240, "h": 90, "format": "HH:mm", "fontSize": 76, "color": "#FFFFFF"}, {"type": "text", "x": 32, "y": 122, "w": 230, "h": 30, "text": "{dayName}, {day} {monthName}", "fontSize": 19, "fill": "#D9DDFF"}, {"type": "bar", "x": 32, "y": 166, "w": 336, "h": 8, "value": "battery", "radius": 4, "track": "#33FFFFFF", "fill": {"type": "linear", "angle": 0, "colors": ["#7CFFE8", "#FF5FA2"]}}, {"type": "text", "x": 264, "y": 120, "w": 104, "h": 30, "text": "{battery}%", "fontSize": 22, "fill": "#FFFFFF", "weight": 700, "align": "right"}]}""",
        """{"frond": 1, "name": "Battery orb", "size": {"cols": 2, "rows": 2}, "background": {"fill": {"type": "linear", "angle": 90, "colors": ["#FFF1F6", "#FFB3CF"]}, "radius": 36}, "layers": [{"type": "circle", "x": 30, "y": 30, "w": 140, "h": 140, "fill": {"type": "linear", "angle": 90, "colors": ["#FF6FA5", "#D6336C"]}, "shadow": {"blur": 18, "dy": 8, "color": "#66D6336C"}}, {"type": "circle", "x": 52, "y": 40, "w": 70, "h": 70, "fill": {"type": "radial", "angle": 135, "colors": ["#99FFFFFF", "#00FFFFFF"]}}, {"type": "arc", "x": 18, "y": 18, "w": 164, "h": 164, "sweep": "battery * 3.6", "stroke": "#D6336C", "strokeWidth": 6, "cap": "round"}, {"type": "text", "x": 30, "y": 70, "w": 140, "h": 46, "text": "{battery}%", "fontSize": 36, "fill": "#FFFFFF", "weight": 700, "align": "center"}, {"type": "text", "x": 30, "y": 116, "w": 140, "h": 24, "text": "BATTERY", "fontSize": 14, "fill": "#FFE3EE", "align": "center", "letterSpacing": 0.2}]}""",
        """{"frond": 1, "name": "Calendar card", "size": {"cols": 2, "rows": 2}, "background": {"fill": "#FFF8F0", "radius": 36}, "layers": [{"type": "rect", "x": 0, "y": 0, "w": 200, "h": 62, "fill": {"type": "linear", "angle": 0, "colors": ["#FF7A45", "#F5455C"]}}, {"type": "text", "x": 0, "y": 14, "w": 200, "h": 34, "text": "{monthName} {year}", "fontSize": 20, "fill": "#FFFFFF", "weight": 700, "align": "center", "letterSpacing": 0.1}, {"type": "text", "x": 0, "y": 70, "w": 200, "h": 84, "text": "{day}", "fontSize": 76, "fill": "#2B1D1A", "weight": 900, "align": "center"}, {"type": "text", "x": 0, "y": 156, "w": 200, "h": 28, "text": "{dayName}", "fontSize": 19, "fill": "#F5455C", "weight": 700, "align": "center"}]}""",
        """{"frond": 1, "name": "Year progress", "size": {"cols": 4, "rows": 2}, "background": {"fill": {"type": "linear", "angle": 135, "colors": ["#06251F", "#0E4D45"]}, "radius": 36}, "layers": [{"type": "text", "x": 28, "y": 24, "w": 240, "h": 28, "text": "{year} PROGRESS", "fontSize": 17, "fill": "#8FE3CF", "letterSpacing": 0.2}, {"type": "text", "x": 28, "y": 60, "w": 300, "h": 66, "text": "{floor(yearday * 100 / 365)}%", "fontSize": 60, "fill": "#FFFFFF", "weight": 700}, {"type": "group", "x": 28, "y": 142, "repeat": 24, "layers": [{"type": "rect", "x": "i * 14.4", "y": 0, "w": 9, "h": 32, "radius": 4, "fill": "#26FFFFFF"}, {"type": "rect", "x": "i * 14.4", "y": 0, "w": 9, "h": 32, "radius": 4, "fill": "#FFD166", "visible": "i <= floor(yearday * 24 / 365)"}]}, {"type": "text", "x": 230, "y": 80, "w": 142, "h": 28, "text": "day {yearday}", "fontSize": 19, "fill": "#8FE3CF", "align": "right"}]}""",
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
