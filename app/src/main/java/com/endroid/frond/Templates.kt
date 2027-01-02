package com.endroid.frond

/** Ready-made widgets to start from or to show an AI. */
object Templates {
    val all = listOf(
        """{"frond": 1, "name": "Liquid glass", "size": {"cols": 4, "rows": 2}, "background": {"fill": {"type": "linear", "angle": 135, "colors": ["#3A1C71", "#D76D77", "#FFAF7B"]}, "radius": 36, "grain": 0.25}, "layers": [{"type": "circle", "x": -30, "y": 90, "w": 160, "h": 160, "fill": "#FF4FC3F7"}, {"type": "polygon", "x": 270, "y": -30, "w": 150, "h": 150, "sides": 5, "inner": 0.5, "fill": "#CCFFE066", "blur": 4}, {"type": "rect", "x": 16, "y": 16, "w": 368, "h": 168, "radius": 28, "backdropBlur": 24, "fill": "#22FFFFFF", "gloss": 0.5}, {"type": "clock", "x": 30, "y": 40, "w": 220, "h": 80, "format": "HH:mm", "fontSize": 64, "color": "#FFFFFF"}, {"type": "text", "x": 44, "y": 128, "w": 220, "h": 30, "text": "{dayName}, {day} {monthName}", "fontSize": 19, "fill": "#FFFFFF"}, {"type": "wave", "x": 268, "y": 46, "w": 108, "h": 108, "radius": 54, "value": "battery", "track": "#33000000", "fill": {"type": "linear", "angle": 90, "colors": ["#B3E5FC", "#0288D1"]}}, {"type": "circle", "x": 268, "y": 46, "w": 108, "h": 108, "stroke": "#80FFFFFF", "strokeWidth": 2, "gloss": 0.8}, {"type": "text", "x": 268, "y": 86, "w": 108, "h": 30, "text": "{battery}%", "fontSize": 24, "weight": 700, "align": "center", "fill": "#FFFFFF", "shadow": {"blur": 6, "color": "#80000000"}}]}""",
        """{"frond": 1, "name": "Frosted glass", "size": {"cols": 4, "rows": 2}, "background": {"fill": "#33FFFFFF", "radius": 36, "grain": 0.5, "innerGlow": {"blur": 14, "color": "#99FFFFFF"}}, "layers": [{"type": "clock", "x": 24, "y": 28, "w": 230, "h": 90, "format": "HH:mm", "fontSize": 72, "color": "auto"}, {"type": "text", "x": 32, "y": 130, "w": 250, "h": 30, "text": "{dayName}, {day} {monthName}", "fontSize": 20, "fill": "auto"}, {"type": "arc", "x": 286, "y": 50, "w": 90, "h": 90, "sweep": "battery * 3.6", "stroke": "auto_accent", "strokeWidth": 10, "cap": "round"}, {"type": "text", "x": 286, "y": 80, "w": 90, "h": 30, "text": "{battery}", "fontSize": 24, "weight": 700, "align": "center", "fill": "auto"}]}""",
        """{"frond": 1, "name": "Agenda", "size": {"cols": 4, "rows": 2}, "background": {"fill": "@surface", "radius": 32}, "layers": [{"type": "text", "x": 24, "y": 18, "w": 200, "h": 26, "text": "UP NEXT", "fontSize": 15, "letterSpacing": 0.2, "fill": "@primary"}, {"type": "text", "x": 24, "y": 52, "w": 352, "h": 36, "text": "{nextEvent}", "fontSize": 28, "weight": 700, "fill": "@onSurface"}, {"type": "text", "x": 24, "y": 90, "w": 352, "h": 24, "text": "{nextEventTime}", "fontSize": 17, "fill": "@muted"}, {"type": "text", "x": 24, "y": 128, "w": 352, "h": 24, "text": "{event2}", "fontSize": 19, "fill": "@onSurface"}, {"type": "text", "x": 24, "y": 154, "w": 352, "h": 22, "text": "{event2Time}", "fontSize": 15, "fill": "@muted"}]}""",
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
        """{"frond":1,"name":"Greeting","size":{"cols":4,"rows":2},
"background":{"fill":{"type":"linear","angle":135,"colors":["#FDEBD0","#F5B7B1"]},"radius":32},"layers":[
{"type":"text","x":24,"y":28,"w":352,"h":56,"text":"{greeting}","fontSize":44,"weight":700,"fit":"shrink","fill":"#4A2C2A"},
{"type":"text","x":24,"y":88,"w":352,"h":30,"text":"{dayLong}, {day} {monthLong}","fontSize":21,"fit":"shrink","fill":"#6E4B47"},
{"type":"bar","x":24,"y":140,"w":352,"h":10,"value":"dayProgress","radius":5,"track":"#33000000","fill":"#C0563F"},
{"type":"text","x":24,"y":158,"w":352,"h":22,"text":"{round(dayProgress)}% of today","case":"upper","fontSize":14,"letterSpacing":0.15,"fill":"#6E4B47"}]}""",
        """{"frond":1,"name":"Sun dial","size":{"cols":2,"rows":2},
"background":{"fill":"#14132B","radius":36},"layers":[
{"type":"group","repeat":24,"layers":[
{"type":"circle","x":"97 + 78 * sin(i * 15)","y":"97 - 78 * cos(i * 15)","w":6,"h":6,"fill":"#40FFFFFF"}]},
{"type":"circle","x":"90 + 78 * sin(dayProgress * 3.6)","y":"90 - 78 * cos(dayProgress * 3.6)","w":20,"h":20,"fill":"#FFC857","shadow":{"blur":14,"color":"#FFFFC857"}},
{"type":"text","x":30,"y":66,"w":140,"h":46,"text":"{hour12}","fontSize":48,"weight":700,"align":"center","fill":"#FFFFFF"},
{"type":"text","x":30,"y":114,"w":140,"h":24,"text":"{dayName}","case":"upper","fontSize":16,"letterSpacing":0.2,"align":"center","fill":"#B9B6E8"}]}""",
        """{"frond":1,"name":"Shortcuts","size":{"cols":4,"rows":1},
"background":{"fill":"@surface","radius":32},"layers":[
{"type":"rect","x":14,"y":20,"w":118,"h":60,"radius":30,"fill":"@primaryContainer","tap":{"action":"open_settings","panel":"wifi"}},
{"type":"text","x":14,"y":20,"w":118,"h":60,"text":"Wi-Fi","fontSize":19,"align":"center","fill":"@onPrimaryContainer"},
{"type":"rect","x":141,"y":20,"w":118,"h":60,"radius":30,"fill":"@primaryContainer","tap":{"action":"open_settings","panel":"bluetooth"}},
{"type":"text","x":141,"y":20,"w":118,"h":60,"text":"Bluetooth","fontSize":19,"align":"center","fill":"@onPrimaryContainer"},
{"type":"rect","x":268,"y":20,"w":118,"h":60,"radius":30,"fill":"@primaryContainer","tap":{"action":"open_calendar"}},
{"type":"text","x":268,"y":20,"w":118,"h":60,"text":"Calendar","fontSize":19,"align":"center","fill":"@onPrimaryContainer"}]}""",
    )
}
