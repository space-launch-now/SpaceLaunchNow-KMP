
# MissionTimelineRow

## Properties
| Name | Type | Description | Notes |
| ------------ | ------------- | ------------- | ------------- |
| **key** | **kotlin.String** | The row key. Stable across builds. |  |
| **kind** | **kotlin.String** | &#x60;liftoff&#x60;, &#x60;event&#x60;, &#x60;docking&#x60;, &#x60;undocking&#x60; or &#x60;landing&#x60;. |  |
| **label** | **kotlin.String** | The row name, ready to show. |  |
| **phase** | **kotlin.String** | &#x60;ascent&#x60;, &#x60;in_space&#x60; or &#x60;return&#x60;. |  |
| **at** | [**kotlin.time.Instant**](kotlin.time.Instant.md) | Null only on a landing row whose date is not known yet. |  |
| **offset** | **kotlin.String** | Time from liftoff (ISO 8601). Null when &#x60;at&#x60; is null. |  |
| **approximate** | **kotlin.Boolean** | True when the time comes from a NET coarser than an hour. |  |
| **place** | **kotlin.String** | Docking target or landing location. |  |
| **port** | **kotlin.String** | Docking port, docking rows only. |  |
| **count** | **kotlin.Int** | 1, or the number of merged events. |  |
| **status** | **kotlin.String** | &#x60;done&#x60;, &#x60;failed&#x60;, &#x60;partial&#x60;, &#x60;skipped&#x60;, or null when not set. |  |
| **note** | **kotlin.String** | The status note, at most 200 characters. |  |



