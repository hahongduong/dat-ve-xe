-- CHOT BAN sau khi MySQL da commit (nguon su that): xoa hold, OR mask vao "sold".
-- ARGV[1] = mask, ARGV[2] = holdId
local mask = tonumber(ARGV[1])
for _, key in ipairs(KEYS) do
  redis.call('HDEL', key, 'h:' .. ARGV[2])
  local sold = tonumber(redis.call('HGET', key, 'sold') or '0')
  redis.call('HSET', key, 'sold', bit.bor(sold, mask))
end
return 0
