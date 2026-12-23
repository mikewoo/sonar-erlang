-module(export_one_function_per_line_macro).
-define(CALLBACKS, [init/1, close/1]).
-export([start/0, stop/0]).
-export(?CALLBACKS).
-export([log/2,
         log/3]).

start() -> ok.
stop() -> ok.
init(_) -> ok.
close(_) -> ok.
log(_, _) -> ok.
log(_, _, _) -> ok.
