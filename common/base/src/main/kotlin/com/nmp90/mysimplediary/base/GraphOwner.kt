package com.nmp90.mysimplediary.base

/**
 * What the application is for receivers, workers and the widget, which Android makes and not we. A feature adds to the graph an interface with what it needs
 * and finds it here: `(context.applicationContext as GraphOwner).graph as MyPart`.
 */
interface GraphOwner { val graph: Any }
