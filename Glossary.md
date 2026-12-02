# EcoTwins

A software-only virtual model of the road in front of Delta University, built from real Google Earth coordinates. It exists to clear the way for ambulances, cut idling emissions, and reject forged data, without any physical hardware.

## Language

### The road

**Road Graph**:
The model of the road as junctions (including the university gate and the hospital) joined by road segments whose lengths come from real coordinates. Covers the gate area up to the nearest hospital and nothing beyond.
_Avoid_: Map, network, layout

**Signal**:
A traffic signal placed at a chosen junction of the Road Graph. These are hypothetical, not existing signals on the real road.
_Avoid_: Traffic light, light

### Digital twin

**Digital Twin**:
The software model of the road that mirrors its state from incoming Sensor Readings and is used to forecast traffic and emissions. Only the geometry is real; the traffic it mirrors is simulated in the demo.
_Avoid_: Virtual copy, virtual road

**Sensor Reading**:
A message reporting traffic conditions at a point on the Road Graph. Real sensors are unavailable because of cost, so in the demo every reading comes from the Demo Feed.
_Avoid_: Sensor data, telemetry

**Demo Feed**:
The built-in source of simulated Sensor Readings, used for demonstration in place of real sensors. It is a Registered Sender: its readings are encrypted and verified exactly as a real sensor's would be.
_Avoid_: Fake sensors, mock data, generator

**Historical Profile**:
Assumed or hand-counted typical traffic by time of day. It drives the simulator's forecasts, and recent Sensor Readings adjust it.
_Avoid_: Prior statistics, training data

**Predicted Event**:
A congestion or road blockage that the simulator expects, based on the Historical Profile adjusted by recent Sensor Readings. A Predicted Event never becomes an Active Emergency on its own.
_Avoid_: Prediction, forecast alert, warning

**Speeding**:
A simulated vehicle exceeding the speed limit. It is a risk factor, not a Predicted Event: it raises the chance of a collision in the simulator, and a collision that blocks the road becomes a Predicted Event of the blockage kind.
_Avoid_: Speed violation, overspeed

**Proposal**:
An alternative (a different route or a signal-timing change) offered in response to a Predicted Event. It takes effect only after the Administrator approves it, and is then issued as a signed Signal Command.
_Avoid_: Suggestion, recommendation, solution

### Emergencies

**Emergency Report**:
A message stating that an incident needs an ambulance at a location on the Road Graph. It becomes an Active Emergency only once accepted: it must be Authentic and, if it came from a Driver, confirmed by the Administrator.
_Avoid_: Alert, call, ticket

**Active Emergency**:
An accepted Emergency Report that an ambulance has not yet resolved. While one exists, ambulance movement takes precedence over every other goal. Only an accepted Emergency Report can create one, never a Predicted Event.
_Avoid_: Open case, live incident

**Urgency Order**:
The ranking of simultaneous Active Emergencies: severity first, then estimated arrival time, then time spent waiting.
_Avoid_: Priority queue, triage score

**Rescue Route**:
The path an ambulance takes to an incident: the one with the lowest predicted travel time that avoids any blocked or incident-affected segment. It is applied automatically for an Active Emergency, with no approval step.
_Avoid_: Safest route, shortest path, safe route

**Rescue Time**:
The time from acceptance of an Emergency Report until the ambulance reaches the incident point.
_Avoid_: Response time, arrival time

### Evaluation

**Baseline Signal Plan**:
A fixed-timing traffic-signal plan with no ambulance priority, used as the comparison point for every reported improvement.
_Avoid_: Normal mode, before, old system

**Idle Emissions**:
CO₂ attributed to vehicles standing still, computed from their idle time and an assumed rate per vehicle class. Vehicles and idle time are simulated.
_Avoid_: Carbon footprint, pollution

### Security

**Network Attacker**:
An adversary who can read, replay, forge, or modify messages in transit but holds no valid keys. Insiders and stolen keys are outside this definition.
_Avoid_: Hacker, intruder, insider

**Registered Sender**:
Any party that holds its own key and may send messages: Institutional Senders, Drivers, and the Demo Feed. Messages from any other sender are rejected.
_Avoid_: User, client, reporter

**Institutional Sender**:
A Registered Sender such as university security or an ambulance station. Its Authentic Emergency Reports are accepted automatically.
_Avoid_: Trusted sender, official source

**Driver**:
A regular road user who logs in on the Driver side and may send Emergency Reports. Each Driver is a Registered Sender, but a Driver's report must be confirmed by the Administrator before it is accepted.
_Avoid_: User, citizen, motorist

**Administrator**:
The logged-in person with decision authority and elevated privileges: confirms Driver reports and approves Proposals. Every decision is signed with the Administrator's key and carries a timestamp and a one-time number, and is verified before it takes effect.
_Avoid_: Operator, official, admin user, superuser

**Authentic**:
Signed by a Registered Sender, unaltered, and not replayed. It says nothing about whether the reported incident actually occurred; that is a separate confirmation.
_Avoid_: Genuine, valid, verified

**Signal Controller**:
The single component that issues Signal Commands, after verifying any signed Administrator decision behind them.
_Avoid_: Traffic server, central unit

**Signal Command**:
An instruction from the Signal Controller to a Signal to change its timing. A Signal obeys it only if its signature verifies.
_Avoid_: Control message, timing change
