-module(spaceafteroperator_match).

-define(CM_POOL, cm_pool).
-define(IS_MQTT_V5, true).

start_link(Id) ->
    ?CM_POOL = Pool = make_pool(Id),
    Pool.

enrich(AckProps) ->
    ?IS_MQTT_V5 = #channel{topic_aliases = Aliases} = Channel,
    {AckProps, Channel}.

multi_line() ->
    ?IS_MQTT_V5 =
    #channel{conn_state = ConnState},
    ConnState.

record_field(Field) ->
    #channel{topic_aliases = Field} = Channel,
    Channel.
