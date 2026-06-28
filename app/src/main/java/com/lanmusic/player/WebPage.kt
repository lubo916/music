package com.lanmusic.player

// 注意：这是 Kotlin raw string，内部不能出现美元符号，否则会被当成字符串模板。
// 因此页面 JS 全部使用字符串拼接，不使用模板字符串。
val WEB_PAGE: String = """
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<title>悦听 · 局域网传输</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: -apple-system, "PingFang SC", "Microsoft YaHei", Segoe UI, Roboto, sans-serif;
    background: linear-gradient(160deg, #6C5CE7 0%, #341f97 100%);
    min-height: 100vh; color: #2d3436; padding: 24px 14px 60px;
  }
  .wrap { max-width: 720px; margin: 0 auto; }
  .head { text-align: center; color: #fff; margin-bottom: 22px; }
  .head h1 { font-size: 26px; font-weight: 700; letter-spacing: 1px; }
  .head p { opacity: .85; margin-top: 6px; font-size: 14px; }
  .card {
    background: #fff; border-radius: 18px; padding: 22px;
    box-shadow: 0 12px 40px rgba(0,0,0,.18); margin-bottom: 18px;
  }
  .drop {
    border: 2px dashed #b2bec3; border-radius: 14px; padding: 38px 16px;
    text-align: center; color: #636e72; cursor: pointer; transition: .2s;
    background: #f7f8fc;
  }
  .drop.hover { border-color: #6C5CE7; background: #efedff; color: #6C5CE7; }
  .drop .big { font-size: 46px; line-height: 1; }
  .drop .t1 { font-size: 17px; font-weight: 600; margin-top: 10px; }
  .drop .t2 { font-size: 13px; margin-top: 6px; opacity: .8; }
  .btn {
    display: inline-block; margin-top: 16px; background: #6C5CE7; color: #fff;
    border: none; border-radius: 10px; padding: 12px 26px; font-size: 15px;
    font-weight: 600; cursor: pointer;
  }
  .btn:active { opacity: .85; }
  input[type=file] { display: none; }
  .section-title { font-size: 15px; font-weight: 700; margin-bottom: 12px; color: #2d3436; display:flex; align-items:center; justify-content: space-between;}
  .refresh { font-size: 13px; color:#6C5CE7; cursor:pointer; background:none;border:none;font-weight:600;}
  .item {
    display: flex; align-items: center; padding: 11px 4px;
    border-bottom: 1px solid #f1f2f6;
  }
  .item:last-child { border-bottom: none; }
  .ic { width: 38px; height: 38px; border-radius: 9px; flex: none;
        background: linear-gradient(135deg,#6C5CE7,#00b894); color:#fff;
        display:flex; align-items:center; justify-content:center; font-size:18px; }
  .meta { flex: 1; min-width: 0; padding: 0 12px; }
  .meta .n { font-size: 14px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .meta .s { font-size: 12px; color: #95a5a6; margin-top: 2px; }
  .bar { height: 6px; background: #ecf0f1; border-radius: 4px; overflow: hidden; margin-top: 6px; }
  .bar > i { display: block; height: 100%; width: 0; background: #6C5CE7; transition: width .15s; }
  .del { background:none;border:none;color:#e17055;font-size:13px;cursor:pointer;font-weight:600;flex:none;}
  .ok { color:#00b894; font-size: 18px; flex:none; }
  .empty { text-align:center; color:#b2bec3; padding: 18px 0; font-size: 14px; }
  .tip { color:#fff; opacity:.8; font-size:12px; text-align:center; margin-top: 4px; line-height:1.6;}
</style>
</head>
<body>
<div class="wrap">
  <div class="head">
    <h1>悦听 · 局域网传输</h1>
    <p>把电脑里的音频拖进来，手机上立刻就能听</p>
  </div>

  <div class="card">
    <div id="drop" class="drop">
      <div class="big">♪</div>
      <div class="t1">点击选择文件，或拖拽到这里</div>
      <div class="t2">支持 mp3 / flac / m4a / wav / ogg 等常见格式，可一次选多个</div>
      <button class="btn" type="button" id="pick">选择音频文件</button>
    </div>
    <input id="file" type="file" accept="audio/*,.mp3,.flac,.m4a,.wav,.ogg,.aac,.ape,.wma" multiple>
    <div id="queue"></div>
  </div>

  <div class="card">
    <div class="section-title">
      <span>手机里的音乐</span>
      <button class="refresh" type="button" id="refresh">刷新</button>
    </div>
    <div id="list"><div class="empty">加载中…</div></div>
  </div>

  <div class="tip">
    提示：手机和电脑要连同一个 WiFi。<br>
    上传后回到手机 App 的「音乐库」即可播放。
  </div>
</div>

<script>
  var drop = document.getElementById('drop');
  var fileInput = document.getElementById('file');
  var queue = document.getElementById('queue');
  var listEl = document.getElementById('list');

  document.getElementById('pick').addEventListener('click', function(e){ e.stopPropagation(); fileInput.click(); });
  drop.addEventListener('click', function(){ fileInput.click(); });
  fileInput.addEventListener('change', function(){ handleFiles(fileInput.files); fileInput.value=''; });
  document.getElementById('refresh').addEventListener('click', refreshList);

  ['dragenter','dragover'].forEach(function(ev){
    drop.addEventListener(ev, function(e){ e.preventDefault(); drop.classList.add('hover'); });
  });
  ['dragleave','drop'].forEach(function(ev){
    drop.addEventListener(ev, function(e){ e.preventDefault(); drop.classList.remove('hover'); });
  });
  drop.addEventListener('drop', function(e){
    if (e.dataTransfer && e.dataTransfer.files) handleFiles(e.dataTransfer.files);
  });

  function fmtSize(b){
    if (b < 1024) return b + ' B';
    if (b < 1048576) return (b/1024).toFixed(1) + ' KB';
    return (b/1048576).toFixed(1) + ' MB';
  }
  function esc(s){
    return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
  }

  var pending = [];
  function handleFiles(files){
    for (var i=0;i<files.length;i++) pending.push(files[i]);
    runQueue();
  }
  var running = false;
  function runQueue(){
    if (running) return;
    var f = pending.shift();
    if (!f) return;
    running = true;
    var row = document.createElement('div');
    row.className = 'item';
    row.innerHTML =
      '<div class="ic">♪</div>' +
      '<div class="meta"><div class="n">' + esc(f.name) + '</div>' +
      '<div class="s">' + fmtSize(f.size) + ' · 上传中</div>' +
      '<div class="bar"><i></i></div></div>';
    queue.insertBefore(row, queue.firstChild);
    var barI = row.querySelector('.bar > i');
    var sEl = row.querySelector('.s');
    uploadFile(f, function(p){ barI.style.width = Math.round(p*100) + '%'; }).then(function(ok){
      running = false;
      if (ok){
        sEl.textContent = fmtSize(f.size) + ' · 完成';
        barI.style.background = '#00b894';
        barI.style.width = '100%';
      } else {
        sEl.textContent = '上传失败，请重试';
        barI.style.background = '#e17055';
      }
      refreshList();
      runQueue();
    });
  }

  function uploadFile(file, onProgress){
    return new Promise(function(resolve){
      var fd = new FormData();
      fd.append('name', encodeURIComponent(file.name));
      fd.append('file', file, file.name);
      var xhr = new XMLHttpRequest();
      xhr.open('POST', '/upload');
      xhr.upload.onprogress = function(e){ if (e.lengthComputable) onProgress(e.loaded / e.total); };
      xhr.onload = function(){ resolve(xhr.status >= 200 && xhr.status < 300); };
      xhr.onerror = function(){ resolve(false); };
      xhr.send(fd);
    });
  }

  function refreshList(){
    fetch('/list').then(function(r){ return r.json(); }).then(function(data){
      var files = (data && data.files) || [];
      if (!files.length){
        listEl.innerHTML = '<div class="empty">还没有音乐，先上传几首吧</div>';
        return;
      }
      var html = '';
      for (var i=0;i<files.length;i++){
        var f = files[i];
        html +=
          '<div class="item">' +
          '<div class="ic">♪</div>' +
          '<div class="meta"><div class="n">' + esc(f.name) + '</div>' +
          '<div class="s">' + fmtSize(f.size) + '</div></div>' +
          '<button class="del" data-name="' + esc(f.name) + '">删除</button>' +
          '</div>';
      }
      listEl.innerHTML = html;
      var dels = listEl.querySelectorAll('.del');
      for (var j=0;j<dels.length;j++){
        dels[j].addEventListener('click', function(){ deleteFile(this.getAttribute('data-name')); });
      }
    }).catch(function(){
      listEl.innerHTML = '<div class="empty">读取失败</div>';
    });
  }

  function deleteFile(name){
    if (!confirm('确定删除「' + name + '」？')) return;
    var fd = new FormData();
    fd.append('name', encodeURIComponent(name));
    fetch('/delete', { method:'POST', body: fd }).then(function(){ refreshList(); });
  }

  refreshList();
</script>
</body>
</html>
"""
