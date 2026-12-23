-module(spaceafteroperator_division).

-export([ratio/2, percent/2, spaced/2, refs/0, guard/2]).
-export_type([t/0]).
-compile({inline, [ratio/2]}).
-compile({ratio_div, A/B}).
-optional_callbacks([percent/2]).
-type t() :: ok.

-define(SHARE(A, B), A/B).

ratio(Part, Total) ->
    Part/Total.

percent(Part, Total) ->
    round((Part/Total) * 100).

spaced(A, B) ->
    A / B.

refs() ->
    F = fun ratio/2,
    G = fun ?MODULE:percent/2,
    <<X:8/binary, Rest/binary>> = <<"abcdefghij">>,
    {F, G, X, Rest}.

guard(A, B) when A/B > 1 ->
    true.

nested(A, B) ->
    <<(base62:encode(<<A/binary, B/binary>>))/binary>>,
    <<A * B/binary>> = A.

-ifdef(TEST).
in_ifdef(A) ->
    A/2.
-endif.

-if(MAX/2 > 1).
cond_div(A, B) ->
    <<A/B>> = A,
    <<A-B>> = A,
    <<Y/signed-integer>> = B,
    <<Z/unsigned-big-integer>> = Z,
    {A, B, Y, Z}.
-elif(MAX/4 > 0).
cond_elif(A) ->
    A.
-endif.
