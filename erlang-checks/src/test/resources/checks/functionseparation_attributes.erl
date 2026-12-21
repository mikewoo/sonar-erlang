-module(attributes).

-export([hello/0, world/0, ok/0]).

-define(VALUE, 42).
hello() ->
    ?VALUE.

-spec world() -> ok.
world() ->
    ok.

-spec ok() -> ok.

ok() ->
    ok.

-type result() :: ok.
good() ->
    ok.
