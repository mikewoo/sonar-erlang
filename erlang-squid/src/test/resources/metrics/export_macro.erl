-module(export_macro).
-define(CALLBACKS, [init/1, close/1]).
-export([start/1]).
-export(?CALLBACKS).

%% Starts the module.
start(Opts) ->
    Opts.

init(_) ->
    ok.

close(_) ->
    ok.
